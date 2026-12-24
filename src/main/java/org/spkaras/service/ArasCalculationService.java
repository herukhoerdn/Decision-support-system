package org.spkaras.service;

import org.spkaras.model.*;
import org.spkaras.repository.*;

import java.sql.SQLException;
import java.util.*;

public class ArasCalculationService {

    private final EmployeeRepository employeeRepository =
            new EmployeeRepository();

    private final CriteriaRepository criteriaRepository =
            new CriteriaRepository();

    private final AttendanceRepository attendanceRepository =
            new AttendanceRepository();

    private final PerformanceAssessmentRepository assessmentRepository =
            new PerformanceAssessmentRepository();

    private static final List<String> CRITERIA_CODES =
            List.of("C1", "C2", "C3", "C4", "C5");

    private static class AlternativeData {
        Employee employee;
        double[] values = new double[5];

        AlternativeData(Employee employee) {
            this.employee = employee;
        }
    }

    public List<ArasResult> calculate(int periodId)
            throws SQLException {

        List<Employee> employees = employeeRepository.findAll();
        List<Criteria> criteriaList = criteriaRepository.findAll();
        List<AttendanceRecord> attendanceList = attendanceRepository.findAll();
        List<PerformanceAssessment> assessmentList = assessmentRepository.findAll();

        if (employees.isEmpty()) {
            throw new IllegalStateException(
                    "Belum ada data pegawai."
            );
        }

        // 1. Memetakan kriteria
        Map<String, Criteria> criteriaMap = new HashMap<>();

        for (Criteria criteria : criteriaList) {
            criteriaMap.put(criteria.getCode(), criteria);
        }

        // 2. Mengambil bobot ROC
        double[] weights = new double[5];
        double totalWeight = 0;

        for (int i = 0; i < CRITERIA_CODES.size(); i++) {

            String code = CRITERIA_CODES.get(i);
            Criteria criteria = criteriaMap.get(code);

            if (criteria == null) {
                throw new IllegalStateException(
                        "Kriteria " + code + " tidak ditemukan."
                );
            }

            if (!"Benefit".equalsIgnoreCase(criteria.getType())) {
                throw new IllegalStateException(
                        "Kriteria " + code + " harus bertipe Benefit."
                );
            }

            if (criteria.getWeight() <= 0) {
                throw new IllegalStateException(
                        "Bobot " + code + " tidak valid."
                );
            }

            weights[i] = criteria.getWeight();
            totalWeight += weights[i];
        }

        if (Math.abs(totalWeight - 1.0) > 0.000001) {
            throw new IllegalStateException(
                    "Total bobot harus 1.00. Total saat ini: "
                            + totalWeight
            );
        }

        // 3. Mengambil jumlah hari kerja
        AssessmentPeriod period =
                new AssessmentPeriodRepository().findById(periodId);

        if (period == null || period.getWorkingDays() <= 0) {
            throw new IllegalStateException(
                    "Periode atau jumlah hari kerja tidak valid."
            );
        }

        int workingDays = period.getWorkingDays();

        // 4. Memetakan data absensi
        Map<Integer, AttendanceRecord> attendanceMap =
                new HashMap<>();

        for (AttendanceRecord record : attendanceList) {
            if (record.getPeriodId() == periodId) {
                attendanceMap.put(record.getEmployeeId(), record);
            }
        }

        // 5. Memetakan penilaian berdasarkan pegawai dan kriteria
        Map<String, Double> assessmentMap = new HashMap<>();

        for (PerformanceAssessment assessment : assessmentList) {
            if (assessment.getPeriodId() == periodId) {
                assessmentMap.put(
                        assessment.getEmployeeId() + "-"
                                + assessment.getCriteriaId(),
                        assessment.getNumericValue()
                );
            }
        }

        // 6. Membentuk matriks keputusan
        List<AlternativeData> alternatives = new ArrayList<>();

        for (Employee employee : employees) {

            AttendanceRecord attendance =
                    attendanceMap.get(employee.getId());

            if (attendance == null) {
                throw new IllegalStateException(
                        "Data absensi pegawai "
                                + employee.getCode()
                                + " belum tersedia."
                );
            }

            // C1: Absensi = (H + T) / hari kerja
            double c1 = (double) attendance.getPresentDays()
                    / workingDays;

            // C2: Kemampuan Teknis
            double c2 = getAssessmentValue(
                    employee.getId(),
                    criteriaMap.get("C2").getId(),
                    assessmentMap
            );

            // C3: Kedisiplinan
            double c3 = getAssessmentValue(
                    employee.getId(),
                    criteriaMap.get("C3").getId(),
                    assessmentMap
            );

            // C4: Kualitas Pelayanan
            double c4 = getAssessmentValue(
                    employee.getId(),
                    criteriaMap.get("C4").getId(),
                    assessmentMap
            );

            // C5: Kerja Sama Tim
            double c5 = getAssessmentValue(
                    employee.getId(),
                    criteriaMap.get("C5").getId(),
                    assessmentMap
            );

            AlternativeData alternative =
                    new AlternativeData(employee);

            alternative.values[0] = c1;
            alternative.values[1] = c2;
            alternative.values[2] = c3;
            alternative.values[3] = c4;
            alternative.values[4] = c5;

            alternatives.add(alternative);
        }

        // 7. Memastikan semua kriteria Benefit
        for (AlternativeData alternative : alternatives) {
            for (double value : alternative.values) {
                if (value < 0) {
                    throw new IllegalStateException(
                            "Nilai kriteria tidak boleh negatif."
                    );
                }
            }
        }

        // 8. Menentukan nilai optimal A0
        double[] a0 = new double[5];

        for (int j = 0; j < 5; j++) {
            final int index = j;

            a0[j] = alternatives.stream()
                    .mapToDouble(a -> a.values[index])
                    .max()
                    .orElseThrow();
        }

        // 9. Menghitung jumlah setiap kolom
        double[] columnSums = new double[5];

        for (int j = 0; j < 5; j++) {

            columnSums[j] = a0[j];

            for (AlternativeData alternative : alternatives) {
                columnSums[j] += alternative.values[j];
            }

            if (columnSums[j] <= 0) {
                throw new IllegalStateException(
                        "Jumlah kolom "
                                + CRITERIA_CODES.get(j)
                                + " tidak valid."
                );
            }
        }

        // 10. Menghitung S0
        double s0 = 0;

        for (int j = 0; j < 5; j++) {
            double normalized = a0[j] / columnSums[j];
            s0 += normalized * weights[j];
        }

        // 11. Menghitung Si dan Ki
        List<ArasResult> results = new ArrayList<>();

        for (AlternativeData alternative : alternatives) {

            double si = 0;

            for (int j = 0; j < 5; j++) {

                double normalized =
                        alternative.values[j] / columnSums[j];

                double weighted = normalized * weights[j];

                si += weighted;
            }

            double ki = si / s0;

            results.add(new ArasResult(
                    alternative.employee.getId(),
                    alternative.employee.getCode(),
                    alternative.employee.getInitials(),
                    si,
                    ki,
                    0
            ));
        }

        // 12. Mengurutkan berdasarkan Ki terbesar
        results.sort(
                Comparator.comparingDouble(ArasResult::getKi)
                        .reversed()
        );

        for (int i = 0; i < results.size(); i++) {

            ArasResult old = results.get(i);

            results.set(i, new ArasResult(
                    old.getEmployeeId(),
                    old.getEmployeeCode(),
                    old.getEmployeeName(),
                    old.getSi(),
                    old.getKi(),
                    i + 1
            ));
        }

        return results;
    }

    private double getAssessmentValue(
            int employeeId,
            int criteriaId,
            Map<String, Double> assessmentMap
    ) {

        String key = employeeId + "-" + criteriaId;

        Double value = assessmentMap.get(key);

        if (value == null) {
            throw new IllegalStateException(
                    "Penilaian pegawai ID "
                            + employeeId
                            + " untuk kriteria ID "
                            + criteriaId
                            + " belum tersedia."
            );
        }

        return value;
    }
}
