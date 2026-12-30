package in.skdv.skdvinbackend.controller.api;

import in.skdv.skdvinbackend.api.LegacyVouchersApi;
import in.skdv.skdvinbackend.api.model.LegacyVoucherResultDto;
import in.skdv.skdvinbackend.model.mapper.LegacyVoucherMapper;
import in.skdv.skdvinbackend.service.ILegacyVoucherService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequiredArgsConstructor
public class LegacyVoucherController implements LegacyVouchersApi {

    private final ILegacyVoucherService legacyVoucherService;
    private final LegacyVoucherMapper legacyVoucherMapper;

    @Override
    @PreAuthorize("hasAuthority('SCOPE_read:vouchers')")
    public LegacyVoucherResultDto readVoucher(String id) {
        log.info("Reading voucher {}", id);
        return new LegacyVoucherResultDto().success(true).payload(legacyVoucherMapper.toDto(legacyVoucherService.findVoucher(id)));
    }

    @Override
    @PreAuthorize("hasAuthority('SCOPE_update:vouchers')")
    public LegacyVoucherResultDto redeemVoucher(String id) {
        log.info("Redeeming voucher {}", id);
        return new LegacyVoucherResultDto().success(true).payload(legacyVoucherMapper.toDto(legacyVoucherService.redeemVoucher(id)));
    }
}
