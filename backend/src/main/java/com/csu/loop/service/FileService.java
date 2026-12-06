package com.csu.loop.service;

import org.springframework.web.multipart.MultipartFile;

/**
 * 文件服务：图片校验、压缩、落盘与目录清理。
 *
 * <p>本项目所有图片落盘都走这里，<b>压缩与落盘只实现一份</b>：</p>
 * <ul>
 *   <li>通用上传入口 {@code POST /api/upload/image}（头像、反馈附件等不绑定业务的图片）
 *       直接调用 {@link #saveImage(MultipartFile, Long)}；</li>
 *   <li>物品图片不单独调上传接口，而由 {@code /api/item/save} 随表单一并提交，
 *       在 Service 内逐张调用同一个 {@link #saveImage(MultipartFile, Long)}。</li>
 * </ul>
 */
public interface FileService {

    /**
     * 保存一张图片：校验 → 等比压缩到宽 1200 → 另存宽 300 缩略图 → 返回相对路径。
     *
     * @param file   上传的图片
     * @param itemId 物品 id；物品图片传入（路径加 itemId 子目录，便于删除物品时整目录清理），
     *               通用图片（头像、反馈附件）传 null
     * @return 主图的相对路径，形如 {@code /upload/202612/{uuid}.png}；
     *         缩略图路径由 {@link #thumbnailPath(String)} 推导
     */
    String saveImage(MultipartFile file, Long itemId);

    /**
     * 由主图相对路径推导缩略图相对路径。
     *
     * <p>约定缩略图与主图同目录、文件名加 {@code _thumb} 后缀，
     * 例如 {@code /upload/202612/abc.png -> /upload/202612/abc_thumb.png}。</p>
     *
     * @param imagePath 主图相对路径
     * @return 缩略图相对路径
     */
    String thumbnailPath(String imagePath);

    /**
     * 删除某物品的全部图片目录（删除物品时调用）。
     *
     * <p>物品图存放于 {@code upload/yyyyMM/{itemId}/}，由于分月存放，
     * 需要扫描根目录下所有 yyyyMM 目录并删除其中同名的 itemId 子目录。</p>
     *
     * @param itemId 物品 id
     */
    void deleteDir(Long itemId);
}
