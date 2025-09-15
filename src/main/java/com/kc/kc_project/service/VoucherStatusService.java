package com.kc.kc_project.service;

import com.kc.kc_project.dto.VoucherStatusDTO;
import com.kc.kc_project.repository.KcRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class VoucherStatusService {
    private final KcRepository repository;

    public void createStatus(VoucherStatusDTO dto) {
        repository.insertStatus(dto);
    }

    public List<VoucherStatusDTO> findAllStatusWithScheduledAmount() {
        List<VoucherStatusDTO> statusList = repository.selectAllStatus();

        if (statusList == null) {
            return new java.util.ArrayList<>();
        }

        for (VoucherStatusDTO status : statusList) {
            Long scheduledAmount = repository.sumScheduledAmountByPeriod(status.getApp_period());
            status.setScheduled_amount(scheduledAmount != null ? scheduledAmount : 0L);

            Long completedAmount = repository.sumCompletedAmountByPeriod(status.getApp_period());
            status.setCompleted_amount(completedAmount);
        }
        return statusList;
    }

    public void updateStatus(VoucherStatusDTO dto) {
        repository.updateStatus(dto);
        repository.updateKimchiPrice(dto.getApp_period(), String.valueOf(dto.getKimchi_price()));

        String appPeriod = dto.getApp_period();
        repository.deleteEligibilityByPeriod(appPeriod);
        if (dto.getEligibleSuppliers() != null && !dto.getEligibleSuppliers().isEmpty()) {
            repository.insertEligibility(appPeriod, dto.getEligibleSuppliers());
        }
    }

    @Transactional
    public VoucherStatusDTO findStatusByPeriod(String appPeriod) {
        VoucherStatusDTO status = repository.selectStatusByPeriod(appPeriod);
        if (status == null) {
            status = new VoucherStatusDTO();
            status.setApp_period(appPeriod);
        }

        String semiAnnualPeriod = convertToSemiAnnualPeriod(appPeriod);
        String priceStr = repository.findKimchiPriceByPeriod(semiAnnualPeriod);
        status.setKimchi_price(priceStr != null ? Long.parseLong(priceStr) : 0L);

        Long scheduledAmount = repository.sumScheduledAmountByPeriod(appPeriod);
        status.setScheduled_amount(scheduledAmount != null ? scheduledAmount : 0L);

        Long completedAmount = repository.sumCompletedAmountByPeriod(appPeriod);
        status.setCompleted_amount(completedAmount != null ? completedAmount : 0L);

        List<Long> eligibleSuppliers = repository.findEligibleSuppliersByPeriod(appPeriod);
        if (status != null) {
            status.setEligibleSuppliers(eligibleSuppliers);
        }

        return status;
    }

    private String convertToSemiAnnualPeriod(String quarterlyPeriod) {
        if (quarterlyPeriod == null || !quarterlyPeriod.contains("/")) {
            // 잘못된 값이 들어오면 그대로 반환하여 null을 유도
            return quarterlyPeriod;
        }
        String[] parts = quarterlyPeriod.split("/");
        String year = parts[0];
        int quarter;
        try {
            quarter = Integer.parseInt(parts[1]);
        } catch (NumberFormatException e) {
            return quarterlyPeriod; // 숫자가 아니면 그대로 반환
        }

        switch (quarter) {
            case 1:
            case 2:
            case 5: // 상반기(5) 자체도 처리
                return year + "/5";
            case 3:
            case 4:
            case 6: // 하반기(6) 자체도 처리
                return year + "/6";
            default:
                return quarterlyPeriod; // 그 외의 경우엔 그대로 반환
        }
    }
}