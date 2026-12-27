package org.spkaras.service;

import org.spkaras.model.*;
import org.spkaras.repository.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.SQLException;
import java.util.*;

public class ArasCalculationService {

    private final EmployeeRepository employeeRepository = new EmployeeRepository();
    private final CriteriaRepository criteriaRepository = new CriteriaRepository();
    private final AssessmentPeriodRepository periodRepository = new AssessmentPeriodRepository();
    private final AttendanceRepository attendanceRepository = new AttendanceRepository();
    private final DailyAttendanceRepository dailyAttendanceRepository = new DailyAttendanceRepository();
    private final PerformanceAssessmentRepository assessmentRepository = new PerformanceAssessmentRepository();
    private final TechnicalSkillAssessmentRepository technicalRepository = new TechnicalSkillAssessmentRepository();
    private final TeamworkEventRepository teamworkEventRepository = new TeamworkEventRepository();
    private final TeamworkAttendanceRepository teamworkAttendanceRepository = new TeamworkAttendanceRepository();
    private final CalculationRepository calculationRepository = new CalculationRepository();
    private final DataProcessingService dataProcessingService = new DataProcessingService();

    public static final List<String> CRITERIA_CODES =
            List.of("C1", "C2", "C3", "C4", "C5");

    public record MatrixRow(
            String alternativeCode,
            String employeeName,
            double[] values
    ) {}

    public record ArasCalculationOutput(
            int runId,
            AssessmentPeriod period,
            List<Criteria> criteria,
            double[] weights,
            double totalWeight,
            double[] a0,
            double[] columnSums,
            double s0,
            List<MatrixRow> decisionMatrix,      // A0 + A1..An (raw X)
            List<MatrixRow> transformedMatrix,   // A0 + A1..An (Benefit=x, Cost=1/x)
            List<MatrixRow> normalizedMatrix,    // A0 + A1..An (R)
            List<MatrixRow> weightedMatrix,      // A0 + A1..An (D = R * W)
            List<ArasResult> orderedResults,     // A1..An with Si, Ki, Ranking
            List<ArasResult> rankedResults       // Sorted by ranking ascending
    ) {}

    private static class AlternativeData {
        Employee employee;
        double[] values = new double[5];

        AlternativeData(Employee employee) {
            this.employee = employee;
        }
    }

    public List<ArasResult> calculate(int periodId) throws SQLException {
        return calculateDetailed(periodId, false).rankedResults();
    }

    public ArasCalculationOutput calculateAndSave(int periodId) throws SQLException {
        return calculateDetailed(periodId, true);
    }

    public ArasCalculationOutput calculateDetailed(int periodId, boolean persistToDatabase)
            throws SQLException {

        List<Employee> employees = employeeRepository.findAll();
        List<Criteria> criteriaList = criteriaRepository.findAll();

        if (employees.isEmpty()) {
            throw new IllegalStateException("Belum ada data pegawai.");
        }

        // 1. Memetakan kriteria C1..C5
        Map<String, Criteria> criteriaMap = new HashMap<>();
        for (Criteria criteria : criteriaList) {
            criteriaMap.put(criteria.getCode(), criteria);
        }

        List<Criteria> orderedCriteria = new ArrayList<>();
        double[] weights = new double[5];
        double totalWeight = 0;

        for (int i = 0; i < CRITERIA_CODES.size(); i++) {
            String code = CRITERIA_CODES.get(i);
            Criteria criteria = criteriaMap.get(code);

            if (criteria == null) {
                throw new IllegalStateException("Kriteria " + code + " tidak ditemukan.");
            }
            if (!"Benefit".equalsIgnoreCase(criteria.getType())
                    && !"Cost".equalsIgnoreCase(criteria.getType())) {
                throw new IllegalStateException("Jenis kriteria " + code + " tidak valid: " + criteria.getType());
            }
            if (criteria.getWeight() <= 0) {
                throw new IllegalStateException("Bobot " + code + " tidak valid.");
            }

            orderedCriteria.add(criteria);
            weights[i] = criteria.getWeight();
            totalWeight += weights[i];
        }

        if (Math.abs(totalWeight - 1.0) > 0.0001) {
            throw new IllegalStateException(
                    "Total bobot harus 1.000. Total saat ini: "
                            + String.format(Locale.US, "%.4f", totalWeight)
            );
        }

        // 2. Mengambil periode & jumlah hari kerja
        AssessmentPeriod period = periodRepository.findById(periodId);
        if (period == null || period.getWorkingDays() <= 0) {
            throw new IllegalStateException("Periode atau jumlah hari kerja tidak valid.");
        }
        int workingDays = period.getWorkingDays();

        // 3. Sumber C1: prioritaskan rekap attendance_records, atau hitung dari daily_attendance_records
        Map<Integer, AttendanceRecord> attendanceMap = new HashMap<>();
        for (AttendanceRecord record : attendanceRepository.findByPeriod(periodId)) {
            attendanceMap.put(record.getEmployeeId(), record);
        }
        Map<Integer, List<DailyAttendance>> dailyMap = new HashMap<>();
        for (DailyAttendance d : dailyAttendanceRepository.findByPeriod(periodId)) {
            dailyMap.computeIfAbsent(d.getEmployeeId(), k -> new ArrayList<>()).add(d);
        }

        // 4. Sumber C2: technical_skill_assessments (modus) jika ada, fallback performance_assessments
        Map<Integer, List<TechnicalSkillAssessment>> techMap = new HashMap<>();
        for (TechnicalSkillAssessment t : technicalRepository.findByPeriod(periodId)) {
            techMap.computeIfAbsent(t.getEmployeeId(), k -> new ArrayList<>()).add(t);
        }
        Map<String, Double> c2SubMap = dataProcessingService.loadSubcriteriaValueMap(
                criteriaMap.get("C2").getId()
        );

        // 5. Sumber C5: teamwork_attendance (jumlah hadir) jika ada, fallback performance_assessments
        List<TeamworkEvent> events = teamworkEventRepository.findByPeriod(periodId);
        Map<Integer, Integer> teamworkPresentCount = new HashMap<>();
        Set<Integer> teamworkRecordedEmployees = new HashSet<>();
        if (!events.isEmpty()) {
            for (TeamworkAttendance ta : teamworkAttendanceRepository.findByPeriod(periodId)) {
                teamworkRecordedEmployees.add(ta.getEmployeeId());
                if ("Hadir".equalsIgnoreCase(ta.getAttendanceStatus())) {
                    teamworkPresentCount.merge(ta.getEmployeeId(), 1, Integer::sum);
                }
            }
        }
        Map<String, Double> c5SubMap = dataProcessingService.loadSubcriteriaValueMap(
                criteriaMap.get("C5").getId()
        );

        // 6. Memetakan performance_assessments
        Map<String, Double> assessmentMap = new HashMap<>();
        for (PerformanceAssessment assessment : assessmentRepository.findByPeriod(periodId)) {
            assessmentMap.put(
                    assessment.getEmployeeId() + "-" + assessment.getCriteriaId(),
                    assessment.getNumericValue()
            );
        }

        // 7. Membentuk matriks keputusan (X)
        List<AlternativeData> alternatives = new ArrayList<>();
        for (Employee employee : employees) {
            // C1 = (H + T) / Hari Kerja
            double c1;
            List<DailyAttendance> dailyRecords = dailyMap.get(employee.getId());
            if (dailyRecords != null && !dailyRecords.isEmpty()) {
                long attended = dailyRecords.stream()
                        .filter(d -> "H".equals(d.getAttendanceStatus()) || "T".equals(d.getAttendanceStatus()))
                        .count();
                c1 = (double) attended / workingDays;
            } else {
                AttendanceRecord attendance = attendanceMap.get(employee.getId());
                if (attendance == null) {
                    throw new IllegalStateException(
                            "Data absensi pegawai " + employee.getCode() + " (" + employee.getInitials() + ") belum tersedia."
                    );
                }
                c1 = (double) attendance.getPresentDays() / workingDays;
            }

            // C2 = Modus dari 4 aspek kemampuan teknis (jika tersedia di tabel detail)
            double c2;
            List<TechnicalSkillAssessment> skills = techMap.get(employee.getId());
            if (skills != null && !skills.isEmpty()) {
                String modus = dataProcessingService.calculateTechnicalModus(skills);
                c2 = dataProcessingService.lookupRatingValue(c2SubMap, modus);
            } else {
                c2 = getAssessmentValue(employee, criteriaMap.get("C2"), assessmentMap);
            }

            // C3 = Kedisiplinan
            double c3 = getAssessmentValue(employee, criteriaMap.get("C3"), assessmentMap);

            // C4 = Kualitas Pelayanan
            double c4 = getAssessmentValue(employee, criteriaMap.get("C4"), assessmentMap);

            // C5 = Jumlah kehadiran kegiatan kerja sama tim (jika tersedia di tabel detail)
            double c5;
            if (!events.isEmpty() && teamworkRecordedEmployees.contains(employee.getId())) {
                int hadirCount = teamworkPresentCount.getOrDefault(employee.getId(), 0);
                String label = hadirCount + " Kali Hadir";
                c5 = c5SubMap.getOrDefault(label.toLowerCase(Locale.ROOT), (double) (Math.min(hadirCount, 4) + 1));
            } else {
                c5 = getAssessmentValue(employee, criteriaMap.get("C5"), assessmentMap);
            }

            AlternativeData alt = new AlternativeData(employee);
            alt.values[0] = c1;
            alt.values[1] = c2;
            alt.values[2] = c3;
            alt.values[3] = c4;
            alt.values[4] = c5;
            alternatives.add(alt);
        }

        // Validasi nilai matriks
        for (AlternativeData alt : alternatives) {
            for (int j = 0; j < 5; j++) {
                double val = alt.values[j];
                if (val < 0) {
                    throw new IllegalStateException("Nilai kriteria tidak boleh negatif.");
                }
                if ("Cost".equalsIgnoreCase(orderedCriteria.get(j).getType()) && val == 0) {
                    throw new IllegalStateException(
                            "Nilai kriteria Cost " + CRITERIA_CODES.get(j) + " tidak boleh 0."
                    );
                }
            }
        }

        // 8. Menentukan alternatif optimal A0 (sesuai Excel: Benefit=MAX, Cost=MIN)
        double[] a0 = new double[5];
        for (int j = 0; j < 5; j++) {
            final int col = j;
            boolean isCost = "Cost".equalsIgnoreCase(orderedCriteria.get(j).getType());
            a0[j] = isCost
                    ? alternatives.stream().mapToDouble(a -> a.values[col]).min().orElseThrow()
                    : alternatives.stream().mapToDouble(a -> a.values[col]).max().orElseThrow();
        }

        // 9. Tahap 2a: Transformasi Cost (1/x) / Benefit (x) sesuai rumus Excel
        double[] a0Transformed = new double[5];
        double[] columnSums = new double[5];
        for (int j = 0; j < 5; j++) {
            boolean isCost = "Cost".equalsIgnoreCase(orderedCriteria.get(j).getType());
            a0Transformed[j] = isCost ? (1.0 / a0[j]) : a0[j];
            columnSums[j] = a0Transformed[j];
        }

        List<MatrixRow> decisionMatrix = new ArrayList<>();
        List<MatrixRow> transformedMatrix = new ArrayList<>();
        decisionMatrix.add(new MatrixRow("A0", "Nilai Optimum (A0)", a0.clone()));
        transformedMatrix.add(new MatrixRow("A0", "Nilai Optimum (A0)", a0Transformed.clone()));

        for (AlternativeData alt : alternatives) {
            double[] trans = new double[5];
            for (int j = 0; j < 5; j++) {
                boolean isCost = "Cost".equalsIgnoreCase(orderedCriteria.get(j).getType());
                trans[j] = isCost ? (1.0 / alt.values[j]) : alt.values[j];
                columnSums[j] += trans[j];
            }
            decisionMatrix.add(new MatrixRow(alt.employee.getCode(), alt.employee.getInitials(), alt.values.clone()));
            transformedMatrix.add(new MatrixRow(alt.employee.getCode(), alt.employee.getInitials(), trans));
        }

        for (int j = 0; j < 5; j++) {
            if (columnSums[j] <= 0) {
                throw new IllegalStateException("Jumlah kolom " + CRITERIA_CODES.get(j) + " tidak valid.");
            }
        }

        // 10. Tahap 2b: Matriks Normalisasi (R) & Tahap 3: Terbobot (D = R * W)
        List<MatrixRow> normalizedMatrix = new ArrayList<>();
        List<MatrixRow> weightedMatrix = new ArrayList<>();
        List<CalculationDetail> detailsToSave = new ArrayList<>();

        double s0 = 0;
        double[] a0Norm = new double[5];
        double[] a0Weighted = new double[5];
        for (int j = 0; j < 5; j++) {
            a0Norm[j] = a0Transformed[j] / columnSums[j];
            a0Weighted[j] = a0Norm[j] * weights[j];
            s0 += a0Weighted[j];
            detailsToSave.add(new CalculationDetail(
                    0, 0, "A0", CRITERIA_CODES.get(j),
                    a0[j], a0Transformed[j], a0Norm[j], a0Weighted[j]
            ));
        }
        normalizedMatrix.add(new MatrixRow("A0", "Nilai Optimum (A0)", a0Norm));
        weightedMatrix.add(new MatrixRow("A0", "Nilai Optimum (A0)", a0Weighted));

        if (s0 <= 0) {
            throw new IllegalStateException("Nilai optimalitas S0 tidak valid.");
        }

        // 11. Tahap 4: Si dan Ki = Si / S0 (tanpa pembulatan di tengah proses)
        List<ArasResult> orderedResults = new ArrayList<>();
        for (int i = 0; i < alternatives.size(); i++) {
            AlternativeData alt = alternatives.get(i);
            double[] trans = transformedMatrix.get(i + 1).values();
            double[] norm = new double[5];
            double[] weighted = new double[5];
            double si = 0;

            for (int j = 0; j < 5; j++) {
                norm[j] = trans[j] / columnSums[j];
                weighted[j] = norm[j] * weights[j];
                si += weighted[j];
                detailsToSave.add(new CalculationDetail(
                        0, 0, alt.employee.getCode(), CRITERIA_CODES.get(j),
                        alt.values[j], trans[j], norm[j], weighted[j]
                ));
            }

            normalizedMatrix.add(new MatrixRow(alt.employee.getCode(), alt.employee.getInitials(), norm));
            weightedMatrix.add(new MatrixRow(alt.employee.getCode(), alt.employee.getInitials(), weighted));

            double ki = si / s0;
            orderedResults.add(new ArasResult(
                    alt.employee.getId(),
                    alt.employee.getCode(),
                    alt.employee.getInitials(),
                    si,
                    ki,
                    0
            ));
        }

        // 12. Tahap 5: Perankingan sesuai Excel: RANK(Ki, range, 0) + COUNTIF(Ki sebelumnya) - 1
        List<Integer> ranks = new ArrayList<>(Collections.nCopies(orderedResults.size(), 0));
        for (int i = 0; i < orderedResults.size(); i++) {
            double ki = orderedResults.get(i).getKi();
            int greaterCount = 0;
            int equalBeforeCount = 0;
            for (int j = 0; j < orderedResults.size(); j++) {
                double other = orderedResults.get(j).getKi();
                if (other > ki) {
                    greaterCount++;
                } else if (j < i && Double.compare(other, ki) == 0) {
                    equalBeforeCount++;
                }
            }
            ranks.set(i, greaterCount + 1 + equalBeforeCount);
        }

        for (int i = 0; i < orderedResults.size(); i++) {
            ArasResult old = orderedResults.get(i);
            orderedResults.set(i, new ArasResult(
                    old.getEmployeeId(),
                    old.getEmployeeCode(),
                    old.getEmployeeName(),
                    old.getSi(),
                    old.getKi(),
                    ranks.get(i)
            ));
        }

        List<ArasResult> rankedResults = new ArrayList<>(orderedResults);
        rankedResults.sort(Comparator.comparingInt(ArasResult::getRanking));

        int runId = 0;
        if (persistToDatabase) {
            runId = calculationRepository.saveRun(periodId, totalWeight, detailsToSave, rankedResults);
        }

        return new ArasCalculationOutput(
                runId,
                period,
                orderedCriteria,
                weights,
                totalWeight,
                a0,
                columnSums,
                s0,
                decisionMatrix,
                transformedMatrix,
                normalizedMatrix,
                weightedMatrix,
                orderedResults,
                rankedResults
        );
    }

    // Pembulatan

    public static double round4(double value) {
        return BigDecimal.valueOf(value)
                .setScale(4, RoundingMode.HALF_UP)
                .doubleValue();
    }
    public static String classify(double ki) {
        double r = round4(ki);
        if (r >= 0.90) {
            return "Sangat Baik";
        } else if (r >= 0.80) {
            return "Baik";
        } else if (r >= 0.70) {
            return "Cukup Baik";
        } else if (r >= 0.50) {
            return "Tidak Baik";
        } else {
            return "Sangat Tidak Baik";
        }
    }

    private double getAssessmentValue(
            Employee employee,
            Criteria criteria,
            Map<String, Double> assessmentMap
    ) {
        String key = employee.getId() + "-" + criteria.getId();
        Double value = assessmentMap.get(key);
        if (value == null) {
            throw new IllegalStateException(
                    "Penilaian pegawai " + employee.getCode() + " (" + employee.getInitials()
                            + ") untuk kriteria " + criteria.getCode() + " - " + criteria.getName()
                            + " belum tersedia."
            );
        }
        return value;
    }
}
