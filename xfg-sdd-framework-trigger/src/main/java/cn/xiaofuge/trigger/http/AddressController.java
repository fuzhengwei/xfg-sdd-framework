package cn.xiaofuge.trigger.http;

import cn.xiaofuge.api.dto.AddressResponseDTO;
import cn.xiaofuge.api.dto.AddressSaveRequestDTO;
import cn.xiaofuge.api.response.Response;
import cn.xiaofuge.domain.trade.model.entity.AddressEntity;
import cn.xiaofuge.domain.trade.service.IAddressService;
import cn.xiaofuge.types.common.AuthContext;
import cn.xiaofuge.types.enums.ResponseCode;
import cn.xiaofuge.types.exception.AppException;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 收货地址接口（实物发货）：增删改查 + 默认地址管理
 * <p>
 * 归属校验在领域服务收口（防越权）；下单（EXPRESS 商品）传 addressNo，
 * 订单快照收件人/电话/地址。
 */
@Slf4j
@RestController
@CrossOrigin("*")
@RequestMapping("/api/v1/trade/address")
public class AddressController {

    @Resource
    private IAddressService addressService;

    /**
     * 保存地址（addressNo 空新增 / 非空更新；首地址自动默认；上限 20）
     * 调试：POST /api/v1/trade/address/save
     */
    @PostMapping("/save")
    public Response<AddressResponseDTO> save(@RequestBody AddressSaveRequestDTO requestDTO) {
        try {
            AddressEntity saved = addressService.save(AuthContext.getUserId(), AddressEntity.builder()
                    .addressNo(requestDTO.getAddressNo())
                    .receiver(requestDTO.getReceiver())
                    .phone(requestDTO.getPhone())
                    .province(requestDTO.getProvince())
                    .city(requestDTO.getCity())
                    .region(requestDTO.getRegion())
                    .detailAddress(requestDTO.getDetailAddress())
                    .isDefault(requestDTO.getIsDefault())
                    .build());
            return buildSuccess(toResponse(saved));
        } catch (Exception e) {
            return buildErrorResponse(e);
        }
    }

    /**
     * 删除地址（归属校验）
     * 调试：POST /api/v1/trade/address/delete?addressNo=ADRxxxx
     */
    @PostMapping("/delete")
    public Response<Boolean> delete(@RequestParam("addressNo") String addressNo) {
        try {
            addressService.delete(AuthContext.getUserId(), addressNo);
            return buildSuccess(true);
        } catch (Exception e) {
            return buildErrorResponse(e);
        }
    }

    /**
     * 设为默认地址
     * 调试：POST /api/v1/trade/address/set-default?addressNo=ADRxxxx
     */
    @PostMapping("/set-default")
    public Response<Boolean> setDefault(@RequestParam("addressNo") String addressNo) {
        try {
            addressService.markDefault(AuthContext.getUserId(), addressNo);
            return buildSuccess(true);
        } catch (Exception e) {
            return buildErrorResponse(e);
        }
    }

    /**
     * 我的地址列表（默认地址优先）
     * 调试：GET /api/v1/trade/address/list
     */
    @GetMapping("/list")
    public Response<List<AddressResponseDTO>> list() {
        try {
            List<AddressResponseDTO> list = addressService.queryByUserId(AuthContext.getUserId())
                    .stream().map(this::toResponse).toList();
            return buildSuccess(list);
        } catch (Exception e) {
            return buildErrorResponse(e);
        }
    }

    private AddressResponseDTO toResponse(AddressEntity address) {
        return AddressResponseDTO.builder()
                .addressNo(address.getAddressNo())
                .receiver(address.getReceiver())
                .phone(address.getPhone())
                .province(address.getProvince())
                .city(address.getCity())
                .region(address.getRegion())
                .detailAddress(address.getDetailAddress())
                .isDefault(address.getIsDefault())
                .createTime(address.getCreateTime())
                .build();
    }

    private <T> Response<T> buildSuccess(T data) {
        return Response.<T>builder()
                .code(ResponseCode.SUCCESS.getCode())
                .info(ResponseCode.SUCCESS.getInfo())
                .data(data)
                .build();
    }

    private <T> Response<T> buildErrorResponse(Exception e) {
        if (e instanceof AppException appException) {
            return Response.<T>builder()
                    .code(appException.getCode())
                    .info(appException.getInfo())
                    .build();
        }
        log.error("收货地址接口未知异常", e);
        return Response.<T>builder()
                .code(ResponseCode.UN_ERROR.getCode())
                .info(ResponseCode.UN_ERROR.getInfo())
                .build();
    }

}
