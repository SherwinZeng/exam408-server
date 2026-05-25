package com.exam408.exam408auth.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.exam408.db.system.SystemUser;
import org.apache.ibatis.annotations.Select;
import org.springframework.stereotype.Repository;

@Repository
public interface SystemUserMapper extends BaseMapper<SystemUser> {

    @Select("select * from sys_user where id = #{githubId}")
    SystemUser selectByGithubId(String githubId);

    @Select("select * from sys_user where email = #{loginId}")
    SystemUser selectByEmail(String loginId);

    @Select("select * from sys_user where phone = #{loginId}")
    SystemUser selectByPhone(String loginId);
}
