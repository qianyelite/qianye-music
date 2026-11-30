package cn.qianye.basic.module.system.dal.mysql.oauth2;

import cn.qianye.basic.framework.common.pojo.PageResult;
import cn.qianye.basic.framework.mybatis.core.mapper.BaseMapperX;
import cn.qianye.basic.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.qianye.basic.module.system.controller.admin.oauth2.vo.client.OAuth2ClientPageReqVO;
import cn.qianye.basic.module.system.dal.dataobject.oauth2.OAuth2ClientDO;
import org.apache.ibatis.annotations.Mapper;


/**
 * OAuth2 客户端 Mapper
 *
 */
@Mapper
public interface OAuth2ClientMapper extends BaseMapperX<OAuth2ClientDO> {

    default PageResult<OAuth2ClientDO> selectPage(OAuth2ClientPageReqVO reqVO) {
        return selectPage(reqVO, new LambdaQueryWrapperX<OAuth2ClientDO>()
                .likeIfPresent(OAuth2ClientDO::getName, reqVO.getName())
                .eqIfPresent(OAuth2ClientDO::getStatus, reqVO.getStatus())
                .orderByDesc(OAuth2ClientDO::getId));
    }

    default OAuth2ClientDO selectByClientId(String clientId) {
        return selectOne(OAuth2ClientDO::getClientId, clientId);
    }

}
