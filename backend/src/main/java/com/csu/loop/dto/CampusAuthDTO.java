package com.csu.loop.dto;

/**
 * 校园身份认证入参。
 *
 * <p>学号 + 校园邮箱验证码。</p>
 */
public class CampusAuthDTO {

    /** 学号 */
    private String studentNo;
    /** 校园邮箱验证码 */
    private String code;

    public String getStudentNo() {
        return studentNo;
    }

    public void setStudentNo(String studentNo) {
        this.studentNo = studentNo;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }
}
