package cn.qianye.basic.module.infra.api.logger;

import cn.qianye.basic.framework.common.biz.infra.logger.ApiErrorLogCommonApi;
import cn.qianye.basic.framework.common.biz.infra.logger.dto.ApiErrorLogCreateReqDTO;
import cn.qianye.basic.module.infra.service.logger.ApiErrorLogService;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

import jakarta.annotation.Resource;

/**
 * API 访问日志的 API 接口
 *
 */
@Service
@Validated
public class ApiErrorLogApiImpl implements ApiErrorLogCommonApi {

    @Resource
    private ApiErrorLogService apiErrorLogService;

    @Override
    public void createApiErrorLog(ApiErrorLogCreateReqDTO createDTO) {
        apiErrorLogService.createApiErrorLog(createDTO);
    }

}
