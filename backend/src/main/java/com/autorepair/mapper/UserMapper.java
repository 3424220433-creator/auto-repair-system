package com.autorepair.mapper;

import com.autorepair.entity.User;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

public interface UserMapper extends BaseMapper<User> {
    @Select("SELECT * FROM sys_user WHERE username = #{username} AND deleted = 0")
    User findByUsername(@Param("username") String username);

    @Update("UPDATE sys_user SET token_version = token_version + 1, updated_at = CURRENT_TIMESTAMP WHERE id = #{id}")
    int incrementTokenVersion(@Param("id") Long id);
}
