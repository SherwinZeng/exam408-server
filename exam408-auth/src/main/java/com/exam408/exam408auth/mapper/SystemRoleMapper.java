package com.exam408.exam408auth.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.exam408.db.system.SystemRole;
import org.apache.ibatis.annotations.Select;
import org.springframework.stereotype.Repository;

@Repository
public interface SystemRoleMapper extends BaseMapper<SystemRole> {

    @Select("select * from sys_role where id = #{userId}")
    SystemRole selectByUserId(String userId);
}
