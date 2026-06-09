package com.ruoyi.xkd.mapper;

import com.ruoyi.xkd.domain.TParamChangeLog;

/**
 * 参数变更记录Mapper接口
 */
public interface TParamChangeLogMapper {
    /**
     * 新增参数变更记录
     *
     * @param tParamChangeLog 参数变更记录
     * @return 结果
     */
    public int insertTParamChangeLog(TParamChangeLog tParamChangeLog);
}
