package org.spkaras.service;

import org.spkaras.model.*;
import org.spkaras.repository.*;

import java.sql.SQLException;
import java.util.*;

public class DataProcessingService {

    // Urutan predikat
    public static final List<String> TECHNICAL_PREDICATE_ORDER = List.of(
            "Sangat Kurang",
            "Kurang",
            "Cukup",
            "Baik",
            "Sangat Baik"
    );

    public static final List<String> TECHNICAL_ASPECT_CODES = List.of(
            "COMPUTER_OFFICE",
            "LETTER_ADMIN",
            "ADMINISTRATION",
            "DATA_REPORT"
    );

    public static final Map<String, String> TECHNICAL_ASPECT_LABELS = Map.of(
            "COMPUTER_OFFICE", "Komputer & Office",
            "LETTER_ADMIN", "Surat & Tata Naskah Dinas",
            "ADMINISTRATION", "Administrasi Kependudukan",
            "DATA_REPORT", "Data & Laporan"
    );

    private final EmployeeRepository employeeRepository = new EmployeeRepository();
    private final AssessmentPeriodRepository periodRepository = new AssessmentPeriodRepository();
    private final CriteriaRepository criteriaRepository = new CriteriaRepository();
    private final SubcriteriaRepository subcriteriaRepository = new SubcriteriaRepository();
    private final DailyAttendanceRepository dailyAttendanceRepository = new DailyAttendanceRepository();
    private final AttendanceRepository attendanceRepository = new AttendanceRepository();
    private final TechnicalSkillAssessmentRepository technicalRepository = new TechnicalSkillAssessmentRepository();
    private final TeamworkEventRepository teamworkEventRepository = new TeamworkEventRepository();
    private final TeamworkAttendanceRepository teamworkAttendanceRepository = new TeamworkAttendanceRepository();
    private final PerformanceAssessmentRepository assessmentRepository = new PerformanceAssessmentRepository();

    public record AttendanceSummaryRow(
            int employeeId,
            String code,
            String name,
            int hadir,
            int terlambat,
            int izin,
            int sakit,
            int tidakHadir,
            int totalHadir,
            int workingDays,
            double nilaiC1
    ) {}

    public record TechnicalSummaryRow(
            int employeeId,
            String code,
            String name,
            String modusPredicate,
            double nilaiC2,
            int countSangatKurang,
            int countKurang,
            int countCukup,
            int countBaik,
            int countSangatBaik,
            int filledAspects
    ) {}

    public record AssessmentSummaryRow(
            int employeeId,
            String code,
            String name,
            String predicate,
            double numericValue
    ) {}

    public record TeamworkSummaryRow(
            int employeeId,
            String code,
            String name,
            int totalPresent,
            int totalEvents,
            String label,
            double nilaiC5
    ) {}

    public record DecisionMatrixRow(
            int employeeId,
            String code,
            String name,
            double c1,
            double c2,
            double c3,
            double c4,
            double c5
    ) {}

    public record RocWeightRow(
            String code,
            String name,
            String type,
            double rawRoc,
            double weight
    ) {}

    public record ProcessingSnapshot(
            AssessmentPeriod period,
            List<RocWeightRow> rocWeights,
            List<AttendanceSummaryRow> c1Rows,
            List<TechnicalSummaryRow> c2Rows,
            List<AssessmentSummaryRow> c3Rows,
            List<AssessmentSummaryRow> c4Rows,
            List<TeamworkSummaryRow> c5Rows,
            List<DecisionMatrixRow> matrixRows
    ) {}

    // Menghitung rekap absensi (H, T, I, S, TH)

    public int syncAttendanceFromDaily(int periodId) throws SQLException {
        AssessmentPeriod period = periodRepository.findById(periodId);
        if (period == null || period.getWorkingDays() <= 0) {
            throw new IllegalStateException("Periode penilaian tidak valid.");
        }

        List<Employee> employees = employeeRepository.findAll();
        List<DailyAttendance> dailyList = dailyAttendanceRepository.findByPeriod(periodId);

        Map<Integer, List<DailyAttendance>> byEmployee = new HashMap<>();
        for (DailyAttendance d : dailyList) {
            byEmployee.computeIfAbsent(d.getEmployeeId(), k -> new ArrayList<>()).add(d);
        }

        int synced = 0;
        for (Employee emp : employees) {
            List<DailyAttendance> records = byEmployee.get(emp.getId());
            if (records == null || records.isEmpty()) {
                continue;
            }
            int h = 0, t = 0, i = 0, s = 0, th = 0;
            for (DailyAttendance d : records) {
                switch (d.getAttendanceStatus()) {
                    case "H" -> h++;
                    case "T" -> t++;
                    case "I" -> i++;
                    case "S" -> s++;
                    case "TH" -> th++;
                    default -> { }
                }
            }

            AttendanceRecord recap = new AttendanceRecord(
                    0,
                    emp.getId(),
                    periodId,
                    h + t,
                    s,
                    i,
                    th,
                    t
            );
            attendanceRepository.upsert(recap);
            synced++;
        }
        return synced;
    }

    //Menghitung modus 4 aspek kemampuan teknis per pegawai

    public int syncTechnicalSkillToC2(int periodId) throws SQLException {
        Criteria c2 = criteriaRepository.findByCode("C2");
        if (c2 == null) {
            throw new IllegalStateException("Kriteria C2 tidak ditemukan.");
        }

        Map<String, Double> subMap = loadSubcriteriaValueMap(c2.getId());
        List<Employee> employees = employeeRepository.findAll();
        List<TechnicalSkillAssessment> skills = technicalRepository.findByPeriod(periodId);

        Map<Integer, List<TechnicalSkillAssessment>> byEmployee = new HashMap<>();
        for (TechnicalSkillAssessment item : skills) {
            byEmployee.computeIfAbsent(item.getEmployeeId(), k -> new ArrayList<>()).add(item);
        }

        int synced = 0;
        for (Employee emp : employees) {
            List<TechnicalSkillAssessment> items = byEmployee.get(emp.getId());
            if (items == null || items.isEmpty()) {
                continue;
            }
            String modus = calculateTechnicalModus(items);
            double numeric = lookupRatingValue(subMap, modus);

            assessmentRepository.upsert(new PerformanceAssessment(
                    0, emp.getId(), periodId, c2.getId(), modus, numeric
            ));
            synced++;
        }
        return synced;
    }

    // Menghitung jumlah kehadiran kegiatan kerja sama tim per pegawai
    public int syncTeamworkToC5(int periodId) throws SQLException {
        Criteria c5 = criteriaRepository.findByCode("C5");
        if (c5 == null) {
            throw new IllegalStateException("Kriteria C5 tidak ditemukan.");
        }

        List<TeamworkEvent> events = teamworkEventRepository.findByPeriod(periodId);
        if (events.isEmpty()) {
            return 0;
        }

        Map<String, Double> subMap = loadSubcriteriaValueMap(c5.getId());
        List<Employee> employees = employeeRepository.findAll();
        List<TeamworkAttendance> attendances = teamworkAttendanceRepository.findByPeriod(periodId);

        Map<Integer, Integer> presentCount = new HashMap<>();
        Set<Integer> employeesWithRecords = new HashSet<>();
        for (TeamworkAttendance ta : attendances) {
            employeesWithRecords.add(ta.getEmployeeId());
            if ("Hadir".equalsIgnoreCase(ta.getAttendanceStatus())) {
                presentCount.merge(ta.getEmployeeId(), 1, Integer::sum);
            }
        }

        int synced = 0;
        for (Employee emp : employees) {
            if (!employeesWithRecords.contains(emp.getId())) {
                continue;
            }
            int hadir = presentCount.getOrDefault(emp.getId(), 0);
            String label = hadir + " Kali Hadir";
            double numeric = subMap.getOrDefault(label.toLowerCase(Locale.ROOT), (double) (Math.min(hadir, 4) + 1));

            assessmentRepository.upsert(new PerformanceAssessment(
                    0, emp.getId(), periodId, c5.getId(), label, numeric
            ));
            synced++;
        }
        return synced;
    }

    public int syncAllDerivedData(int periodId) throws SQLException {
        return syncAttendanceFromDaily(periodId)
                + syncTechnicalSkillToC2(periodId)
                + syncTeamworkToC5(periodId);
    }

    public String calculateTechnicalModus(List<TechnicalSkillAssessment> items) {
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (String predicate : TECHNICAL_PREDICATE_ORDER) {
            counts.put(predicate, 0);
        }
        for (TechnicalSkillAssessment item : items) {
            counts.computeIfPresent(item.getPredicate(), (k, v) -> v + 1);
        }

        String bestPredicate = TECHNICAL_PREDICATE_ORDER.get(0);
        int bestCount = -1;
        for (String predicate : TECHNICAL_PREDICATE_ORDER) {
            int count = counts.getOrDefault(predicate, 0);
            if (count > bestCount) {
                bestCount = count;
                bestPredicate = predicate;
            }
        }
        return bestPredicate;
    }

    public double lookupRatingValue(Map<String, Double> subcriteriaMap, String predicate) {
        if (predicate == null) {
            return 0;
        }
        Double found = subcriteriaMap.get(predicate.trim().toLowerCase(Locale.ROOT));
        if (found != null) {
            return found;
        }
        return switch (predicate.trim().toLowerCase(Locale.ROOT)) {
            case "sangat baik" -> 5.0;
            case "baik" -> 4.0;
            case "cukup" -> 3.0;
            case "kurang" -> 2.0;
            case "sangat kurang" -> 1.0;
            default -> 0.0;
        };
    }

    public Map<String, Double> loadSubcriteriaValueMap(int criteriaId) throws SQLException {
        Map<String, Double> map = new HashMap<>();
        for (Subcriteria sc : subcriteriaRepository.findByCriteriaId(criteriaId)) {
            map.put(sc.getLabel().trim().toLowerCase(Locale.ROOT), sc.getNumericValue());
        }
        return map;
    }

    public static double[] getRawRocWeights() {
        int n = 5;
        double[] roc = new double[n];
        for (int i = 0; i < n; i++) {
            double sum = 0;
            for (int j = i + 1; j <= n; j++) {
                sum += 1.0 / j;
            }
            roc[i] = sum / n;
        }
        return roc;
    }

    public static double[] getExcelRocWeights() {
        return new double[]{0.457, 0.257, 0.156, 0.090, 0.040};
    }

    public ProcessingSnapshot buildSnapshot(int periodId) throws SQLException {
        AssessmentPeriod period = periodRepository.findById(periodId);
        if (period == null) {
            throw new IllegalStateException("Periode penilaian tidak ditemukan.");
        }

        List<Employee> employees = employeeRepository.findAll();
        List<Criteria> criteriaList = criteriaRepository.findAll();
        Map<String, Criteria> criteriaMap = new HashMap<>();
        for (Criteria c : criteriaList) {
            criteriaMap.put(c.getCode(), c);
        }

        double[] rawRoc = getRawRocWeights();
        List<String> codes = List.of("C1", "C2", "C3", "C4", "C5");
        List<RocWeightRow> rocRows = new ArrayList<>();
        for (int i = 0; i < codes.size(); i++) {
            Criteria c = criteriaMap.get(codes.get(i));
            if (c != null) {
                rocRows.add(new RocWeightRow(c.getCode(), c.getName(), c.getType(), rawRoc[i], c.getWeight()));
            }
        }
        Map<Integer, List<DailyAttendance>> dailyByEmp = new HashMap<>();
        for (DailyAttendance d : dailyAttendanceRepository.findByPeriod(periodId)) {
            dailyByEmp.computeIfAbsent(d.getEmployeeId(), k -> new ArrayList<>()).add(d);
        }
        Map<Integer, AttendanceRecord> recapByEmp = new HashMap<>();
        for (AttendanceRecord r : attendanceRepository.findByPeriod(periodId)) {
            recapByEmp.put(r.getEmployeeId(), r);
        }
        Map<Integer, List<TechnicalSkillAssessment>> techByEmp = new HashMap<>();
        for (TechnicalSkillAssessment t : technicalRepository.findByPeriod(periodId)) {
            techByEmp.computeIfAbsent(t.getEmployeeId(), k -> new ArrayList<>()).add(t);
        }
        List<TeamworkEvent> events = teamworkEventRepository.findByPeriod(periodId);
        Map<Integer, Integer> teamPresentByEmp = new HashMap<>();
        Set<Integer> teamHasRecord = new HashSet<>();
        for (TeamworkAttendance ta : teamworkAttendanceRepository.findByPeriod(periodId)) {
            teamHasRecord.add(ta.getEmployeeId());
            if ("Hadir".equalsIgnoreCase(ta.getAttendanceStatus())) {
                teamPresentByEmp.merge(ta.getEmployeeId(), 1, Integer::sum);
            }
        }

        Map<String, PerformanceAssessment> paMap = new HashMap<>();
        for (PerformanceAssessment pa : assessmentRepository.findByPeriod(periodId)) {
            paMap.put(pa.getEmployeeId() + "-" + pa.getCriteriaId(), pa);
        }

        Criteria c2 = criteriaMap.get("C2");
        Criteria c3 = criteriaMap.get("C3");
        Criteria c4 = criteriaMap.get("C4");
        Criteria c5 = criteriaMap.get("C5");

        Map<String, Double> c2Sub = c2 != null ? loadSubcriteriaValueMap(c2.getId()) : Map.of();
        Map<String, Double> c5Sub = c5 != null ? loadSubcriteriaValueMap(c5.getId()) : Map.of();

        int workingDays = period.getWorkingDays();
        List<AttendanceSummaryRow> c1Rows = new ArrayList<>();
        List<TechnicalSummaryRow> c2Rows = new ArrayList<>();
        List<AssessmentSummaryRow> c3Rows = new ArrayList<>();
        List<AssessmentSummaryRow> c4Rows = new ArrayList<>();
        List<TeamworkSummaryRow> c5Rows = new ArrayList<>();
        List<DecisionMatrixRow> matrixRows = new ArrayList<>();

        for (Employee emp : employees) {
            // C1
            int h = 0, t = 0, izin = 0, sakit = 0, th = 0, totalHadir = 0;
            List<DailyAttendance> daily = dailyByEmp.get(emp.getId());
            if (daily != null && !daily.isEmpty()) {
                for (DailyAttendance d : daily) {
                    switch (d.getAttendanceStatus()) {
                        case "H" -> h++;
                        case "T" -> t++;
                        case "I" -> izin++;
                        case "S" -> sakit++;
                        case "TH" -> th++;
                        default -> { }
                    }
                }
                totalHadir = h + t;
            } else {
                AttendanceRecord rec = recapByEmp.get(emp.getId());
                if (rec != null) {
                    totalHadir = rec.getPresentDays();
                    t = rec.getLateCount();
                    h = Math.max(0, totalHadir - t);
                    izin = rec.getPermissionDays();
                    sakit = rec.getSickDays();
                    th = rec.getAbsentDays();
                }
            }
            double c1Val = workingDays > 0 ? (double) totalHadir / workingDays : 0.0;
            c1Rows.add(new AttendanceSummaryRow(
                    emp.getId(), emp.getCode(), emp.getInitials(),
                    h, t, izin, sakit, th, totalHadir, workingDays, c1Val
            ));

            // C2
            List<TechnicalSkillAssessment> skills = techByEmp.getOrDefault(emp.getId(), List.of());
            int[] counts = new int[5];
            for (TechnicalSkillAssessment s : skills) {
                int idx = TECHNICAL_PREDICATE_ORDER.indexOf(s.getPredicate());
                if (idx >= 0) counts[idx]++;
            }
            String c2Pred = "-";
            double c2Val = 0.0;
            if (!skills.isEmpty()) {
                c2Pred = calculateTechnicalModus(skills);
                c2Val = lookupRatingValue(c2Sub, c2Pred);
            } else if (c2 != null) {
                PerformanceAssessment pa = paMap.get(emp.getId() + "-" + c2.getId());
                if (pa != null) {
                    c2Pred = pa.getPredicate();
                    c2Val = pa.getNumericValue();
                }
            }
            c2Rows.add(new TechnicalSummaryRow(
                    emp.getId(), emp.getCode(), emp.getInitials(),
                    c2Pred, c2Val, counts[0], counts[1], counts[2], counts[3], counts[4], skills.size()
            ));

            // C3
            String c3Pred = "-";
            double c3Val = 0.0;
            if (c3 != null) {
                PerformanceAssessment pa = paMap.get(emp.getId() + "-" + c3.getId());
                if (pa != null) {
                    c3Pred = pa.getPredicate();
                    c3Val = pa.getNumericValue();
                }
            }
            c3Rows.add(new AssessmentSummaryRow(emp.getId(), emp.getCode(), emp.getInitials(), c3Pred, c3Val));

            // C4
            String c4Pred = "-";
            double c4Val = 0.0;
            if (c4 != null) {
                PerformanceAssessment pa = paMap.get(emp.getId() + "-" + c4.getId());
                if (pa != null) {
                    c4Pred = pa.getPredicate();
                    c4Val = pa.getNumericValue();
                }
            }
            c4Rows.add(new AssessmentSummaryRow(emp.getId(), emp.getCode(), emp.getInitials(), c4Pred, c4Val));

            // C5
            int present = 0;
            String c5Label = "-";
            double c5Val = 0.0;
            if (!events.isEmpty() && teamHasRecord.contains(emp.getId())) {
                present = teamPresentByEmp.getOrDefault(emp.getId(), 0);
                c5Label = present + " Kali Hadir";
                c5Val = c5Sub.getOrDefault(c5Label.toLowerCase(Locale.ROOT), (double) (Math.min(present, 4) + 1));
            } else if (c5 != null) {
                PerformanceAssessment pa = paMap.get(emp.getId() + "-" + c5.getId());
                if (pa != null) {
                    c5Label = pa.getPredicate();
                    c5Val = pa.getNumericValue();
                    present = (int) Math.max(0, Math.round(c5Val - 1));
                }
            }
            c5Rows.add(new TeamworkSummaryRow(
                    emp.getId(), emp.getCode(), emp.getInitials(),
                    present, events.size(), c5Label, c5Val
            ));

            matrixRows.add(new DecisionMatrixRow(
                    emp.getId(), emp.getCode(), emp.getInitials(),
                    c1Val, c2Val, c3Val, c4Val, c5Val
            ));
        }

        return new ProcessingSnapshot(period, rocRows, c1Rows, c2Rows, c3Rows, c4Rows, c5Rows, matrixRows);
    }
}
