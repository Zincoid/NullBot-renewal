package com.zincoid.nullbot.core.platform.persistence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.zincoid.nullbot.core.platform.persistence.po.GroupSetting;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface GroupSettingMapper extends BaseMapper<GroupSetting> {
}
