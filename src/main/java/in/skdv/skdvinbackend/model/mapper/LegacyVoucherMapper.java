package in.skdv.skdvinbackend.model.mapper;

import in.skdv.skdvinbackend.model.domain.LegacyVoucher;
import in.skdv.skdvinbackend.api.model.LegacyVoucherDto;
import in.skdv.skdvinbackend.model.entity.voucher.legacy.LegacyVoucherDocument;
import org.mapstruct.Mapper;

@Mapper
public interface LegacyVoucherMapper {
    LegacyVoucherDto toDto(LegacyVoucher legacyVoucher);
    LegacyVoucher toDomain(LegacyVoucherDocument legacyVoucher);
    LegacyVoucherDocument toDocument(LegacyVoucher voucher);
}
