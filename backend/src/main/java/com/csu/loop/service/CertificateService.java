package com.csu.loop.service;

import com.csu.loop.vo.DonationVO;

/**
 * 捐赠凭证服务：用 iText 生成含中文与验真二维码的 PDF，并负责落盘读盘。
 *
 * <p>凭证由审核通过后异步生成并落盘缓存，下载接口优先读缓存、缺失时现场重生。
 * PDF 生成失败不影响审核事务，调用方只记日志即可。</p>
 */
public interface CertificateService {

    /**
     * 生成凭证 PDF 字节（不落盘），含捐赠人、物品、社团、时间、凭证号与验真二维码。
     *
     * <p>中文必须指定中文字体，否则导出为方框。</p>
     *
     * @param vo 捐赠出参（须含 certificateNo 与展示字段）
     * @return PDF 字节
     */
    byte[] render(DonationVO vo);

    /**
     * 生成并落盘，返回相对路径；失败仅记日志并返回 null（供事务提交后调用）。
     *
     * @param vo 捐赠出参
     * @return 相对路径（如 {@code /upload/certificate/CSU202612000001.pdf}），失败返回 null
     */
    String generateQuietly(DonationVO vo);

    /**
     * 读缓存文件；不存在或读取失败时现场重生并落盘。
     *
     * @param vo 捐赠出参
     * @return PDF 字节
     * @throws com.csu.loop.exception.BizException 生成失败时抛系统异常
     */
    byte[] loadOrGenerate(DonationVO vo);
}
