package com.reading.system.config;

import java.lang.annotation.*;

/**
 * 需要管理员权限的注解
 */
@Target({ElementType.TYPE, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface RequireAdmin {
}
