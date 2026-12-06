package com.csu.loop.controller;

import com.csu.loop.common.PageResult;
import com.csu.loop.common.Result;
import com.csu.loop.dto.DonationApplyDTO;
import com.csu.loop.dto.DonationAuditDTO;
import com.csu.loop.dto.DonationClaimDTO;
import com.csu.loop.query.DonationQuery;
import com.csu.loop.service.CertificateService;
import com.csu.loop.service.DonationService;
import com.csu.loop.vo.DonationVO;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 闲置快捐入口：申请、列表、审核、领取、凭证下载。
 *
 * <p>只做参数转发；校验、状态机、条件更新全在 {@link DonationService}，
 * 凭证 PDF 生成在 {@link CertificateService}。</p>
 */
@RestController
@RequestMapping("/api/donation")
public class DonationController {

    private final DonationService donationService;
    private final CertificateService certificateService;

    public DonationController(DonationService donationService,
                              CertificateService certificateService) {
        this.donationService = donationService;
        this.certificateService = certificateService;
    }

    /**
     * POST /api/donation/apply：申请捐赠，返回捐赠记录 id。
     *
     * @param dto 物品 id 与接收社团 id
     */
    @PostMapping("/apply")
    public Result<Integer> apply(@RequestBody DonationApplyDTO dto) {
        return Result.ok(donationService.apply(dto));
    }

    /**
     * GET /api/donation/list：捐赠列表，scope=mine 我捐出的 / claimable 待领取。
     *
     * @param query 范围、社团与页码
     * @return 分页结果
     */
    @GetMapping("/list")
    public Result<PageResult<DonationVO>> list(DonationQuery query) {
        return Result.ok(donationService.list(query));
    }

    /**
     * POST /api/donation/audit：社团审核（通过 / 驳回）。
     *
     * @param dto 记录 id、审核结果与意见
     */
    @PostMapping("/audit")
    public Result<Void> audit(@RequestBody DonationAuditDTO dto) {
        donationService.audit(dto);
        return Result.ok();
    }

    /**
     * POST /api/donation/claim：在校学生领取。
     *
     * @param dto 记录 id
     */
    @PostMapping("/claim")
    public Result<Void> claim(@RequestBody DonationClaimDTO dto) {
        donationService.claim(dto);
        return Result.ok();
    }

    /**
     * GET /api/donation/certificate/{id}：下载捐赠凭证 PDF。
     *
     * <p>读取审核提交后预生成的落盘凭证；缺失时现场重生（即「稍后重试」）。</p>
     *
     * @param id 捐赠记录 id
     * @return PDF 字节流
     */
    @GetMapping("/certificate/{id}")
    public ResponseEntity<byte[]> certificate(@PathVariable("id") Integer id) {
        DonationVO vo = donationService.certificate(id);
        byte[] pdf = certificateService.loadOrGenerate(vo);
        // 凭证号为纯 ASCII（CSU+数字），可直接拼进 Content-Disposition
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.set(HttpHeaders.CONTENT_DISPOSITION,
                "attachment; filename=\"" + vo.getCertificateNo() + ".pdf\"");
        return ResponseEntity.ok().headers(headers).body(pdf);
    }
}
