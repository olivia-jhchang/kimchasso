package com.kc.kc_project.service;

import com.kc.kc_project.dto.VoucherStatusDTO;
import com.kc.kc_project.repository.KcRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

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
    }

    public VoucherStatusDTO findStatusByPeriod(String appPeriod) {
        VoucherStatusDTO status = repository.selectStatusByPeriod(appPeriod);
        if (status == null) {
            status = new VoucherStatusDTO();
            status.setApp_period(appPeriod);
        }

        Long scheduledAmount = repository.sumScheduledAmountByPeriod(appPeriod);
        status.setScheduled_amount(scheduledAmount != null ? scheduledAmount : 0L);

        Long completedAmount = repository.sumCompletedAmountByPeriod(appPeriod);
        status.setCompleted_amount(completedAmount != null ? completedAmount : 0L);

        return status;
    }
}