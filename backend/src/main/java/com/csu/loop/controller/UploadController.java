package com.csu.loop.controller;

import com.csu.loop.common.Result;
import com.csu.loop.service.FileService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * 通用图片上传接口。
 *
 * <p>面向不绑定业务的图片（头像、反馈附件等）。物品图片<b>不走这里</b>，
 * 由 {@code /api/item/save} 随表单一次性提交，二者共用
 * {@link FileService#saveImage} 的压缩与落盘逻辑。</p>
 *
 * <p>返回相对路径（如 {@code /upload/202612/xxx.png}），域名由前端拼接。</p>
 */
@RestController
@RequestMapping("/api/upload")
public class UploadController {

    private final FileService fileService;

    public UploadController(FileService fileService) {
        this.fileService = fileService;
    }

    /**
     * POST /api/upload/image
     *
     * <p>表单字段名固定为 {@code file}，与前端 FormData 约定一致。
     * itemId 传 null，走通用图片目录。</p>
     *
     * @param file 图片文件，单张 ≤ 2MB，仅 jpg / png
     * @return 主图相对路径
     */
    @PostMapping("/image")
    public Result<String> uploadImage(@RequestParam("file") MultipartFile file) {
        return Result.ok(fileService.saveImage(file, null));
    }
}
