package app.meld.android.model

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import app.meld.android.R
import java.io.File
import java.text.NumberFormat
import java.util.Base64
import java.util.Locale

enum class MeldMode(@StringRes val labelRes: Int) {
    ALL(R.string.mode_all),
    CONVERT(R.string.mode_convert),
    TOOLS(R.string.mode_tools)
}

enum class MeldCategory(@StringRes val labelRes: Int) {
    ALL(R.string.category_all),
    PDF_DOCS(R.string.category_pdfs),
    SLIDES(R.string.category_slides),
    IMAGE_STUDIO(R.string.category_images),
    AUDIO_VIDEO(R.string.category_audio),
    DATA_TABLES(R.string.category_tables_zip)
}

enum class MeldToolId(
    @StringRes val titleRes: Int,
    @StringRes val badgeRes: Int,
    @StringRes val subtitleRes: Int,
    @StringRes val ctaLabelRes: Int,
    @StringRes val resultHeadlineRes: Int,
    val mode: MeldMode,
    val category: MeldCategory,
    val supportedExtensions: Set<String>,
    val outputExtension: String
) {
    // ========================
    // IMAGE CONVERSIONS
    // ========================
    IMG_TO_JPG(
        titleRes = R.string.tool_img_to_jpg_title,
        badgeRes = R.string.tool_img_to_jpg_badge,
        subtitleRes = R.string.tool_img_to_jpg_subtitle,
        ctaLabelRes = R.string.tool_img_to_jpg_cta,
        resultHeadlineRes = R.string.tool_img_to_jpg_result,
        mode = MeldMode.CONVERT,
        category = MeldCategory.IMAGE_STUDIO,
        supportedExtensions = setOf("png", "jpg", "jpeg", "webp", "bmp", "tiff", "tif", "heic", "heif"),
        outputExtension = "jpg"
    ),
    IMG_TO_PNG(
        titleRes = R.string.tool_img_to_png_title,
        badgeRes = R.string.tool_img_to_png_badge,
        subtitleRes = R.string.tool_img_to_png_subtitle,
        ctaLabelRes = R.string.tool_img_to_png_cta,
        resultHeadlineRes = R.string.tool_img_to_png_result,
        mode = MeldMode.CONVERT,
        category = MeldCategory.IMAGE_STUDIO,
        supportedExtensions = setOf("png", "jpg", "jpeg", "webp", "bmp", "tiff", "tif", "heic", "heif"),
        outputExtension = "png"
    ),
    IMG_TO_WEBP(
        titleRes = R.string.tool_img_to_webp_title,
        badgeRes = R.string.tool_img_to_webp_badge,
        subtitleRes = R.string.tool_img_to_webp_subtitle,
        ctaLabelRes = R.string.tool_img_to_webp_cta,
        resultHeadlineRes = R.string.tool_img_to_webp_result,
        mode = MeldMode.CONVERT,
        category = MeldCategory.IMAGE_STUDIO,
        supportedExtensions = setOf("png", "jpg", "jpeg", "webp", "bmp", "tiff", "tif", "heic", "heif"),
        outputExtension = "webp"
    ),
    IMG_TO_BMP(
        titleRes = R.string.tool_img_to_bmp_title,
        badgeRes = R.string.tool_img_to_bmp_badge,
        subtitleRes = R.string.tool_img_to_bmp_subtitle,
        ctaLabelRes = R.string.tool_img_to_bmp_cta,
        resultHeadlineRes = R.string.tool_img_to_bmp_result,
        mode = MeldMode.CONVERT,
        category = MeldCategory.IMAGE_STUDIO,
        supportedExtensions = setOf("png", "jpg", "jpeg", "webp", "bmp", "tiff", "tif", "heic", "heif"),
        outputExtension = "bmp"
    ),
    IMG_TO_TIFF(
        titleRes = R.string.tool_img_to_tiff_title,
        badgeRes = R.string.tool_img_to_tiff_badge,
        subtitleRes = R.string.tool_img_to_tiff_subtitle,
        ctaLabelRes = R.string.tool_img_to_tiff_cta,
        resultHeadlineRes = R.string.tool_img_to_tiff_result,
        mode = MeldMode.CONVERT,
        category = MeldCategory.IMAGE_STUDIO,
        supportedExtensions = setOf("png", "jpg", "jpeg", "webp", "bmp", "tiff", "tif", "heic", "heif"),
        outputExtension = "tiff"
    ),
    IMG_TO_PDF(
        titleRes = R.string.tool_img_to_pdf_title,
        badgeRes = R.string.tool_img_to_pdf_badge,
        subtitleRes = R.string.tool_img_to_pdf_subtitle,
        ctaLabelRes = R.string.tool_img_to_pdf_cta,
        resultHeadlineRes = R.string.tool_img_to_pdf_result,
        mode = MeldMode.CONVERT,
        category = MeldCategory.IMAGE_STUDIO,
        supportedExtensions = setOf("png", "jpg", "jpeg", "webp", "bmp", "tiff", "tif", "heic", "heif"),
        outputExtension = "pdf"
    ),

    // ========================
    // IMAGE STUDIO TOOLS
    // ========================
    REMOVE_BG(
        titleRes = R.string.tool_remove_bg_title,
        badgeRes = R.string.tool_remove_bg_badge,
        subtitleRes = R.string.tool_remove_bg_subtitle,
        ctaLabelRes = R.string.tool_remove_bg_cta,
        resultHeadlineRes = R.string.tool_remove_bg_result,
        mode = MeldMode.TOOLS,
        category = MeldCategory.IMAGE_STUDIO,
        supportedExtensions = setOf("png", "jpg", "jpeg", "webp", "bmp", "tiff", "tif", "heic", "heif"),
        outputExtension = "png"
    ),
    COMPRESS(
        titleRes = R.string.tool_compress_img_title,
        badgeRes = R.string.tool_compress_img_badge,
        subtitleRes = R.string.tool_compress_img_subtitle,
        ctaLabelRes = R.string.tool_compress_img_cta,
        resultHeadlineRes = R.string.tool_compress_img_result,
        mode = MeldMode.TOOLS,
        category = MeldCategory.IMAGE_STUDIO,
        supportedExtensions = setOf("png", "jpg", "jpeg", "webp", "bmp", "tiff", "tif", "heic", "heif"),
        outputExtension = "jpg"
    ),
    RESIZE_IMAGE(
        titleRes = R.string.tool_resize_image_title,
        badgeRes = R.string.tool_resize_image_badge,
        subtitleRes = R.string.tool_resize_image_subtitle,
        ctaLabelRes = R.string.tool_resize_image_cta,
        resultHeadlineRes = R.string.tool_resize_image_result,
        mode = MeldMode.TOOLS,
        category = MeldCategory.IMAGE_STUDIO,
        supportedExtensions = setOf("png", "jpg", "jpeg", "webp", "bmp", "tiff", "tif", "heic", "heif"),
        outputExtension = "png"
    ),
    COLLAGE(
        titleRes = R.string.tool_collage_title,
        badgeRes = R.string.tool_collage_badge,
        subtitleRes = R.string.tool_collage_subtitle,
        ctaLabelRes = R.string.tool_collage_cta,
        resultHeadlineRes = R.string.tool_collage_result,
        mode = MeldMode.TOOLS,
        category = MeldCategory.IMAGE_STUDIO,
        supportedExtensions = setOf("png", "jpg", "jpeg", "webp", "bmp", "tiff", "tif", "heic", "heif"),
        outputExtension = "png"
    ),
    STRIP_EXIF(
        titleRes = R.string.tool_strip_exif_title,
        badgeRes = R.string.tool_strip_exif_badge,
        subtitleRes = R.string.tool_strip_exif_subtitle,
        ctaLabelRes = R.string.tool_strip_exif_cta,
        resultHeadlineRes = R.string.tool_strip_exif_result,
        mode = MeldMode.TOOLS,
        category = MeldCategory.IMAGE_STUDIO,
        supportedExtensions = setOf("png", "jpg", "jpeg", "webp", "bmp", "tiff", "tif", "heic", "heif"),
        outputExtension = "png"
    ),
    SCAN_QR(
        titleRes = R.string.tool_scan_qr_title,
        badgeRes = R.string.tool_scan_qr_badge,
        subtitleRes = R.string.tool_scan_qr_subtitle,
        ctaLabelRes = R.string.tool_scan_qr_cta,
        resultHeadlineRes = R.string.tool_scan_qr_result,
        mode = MeldMode.TOOLS,
        category = MeldCategory.IMAGE_STUDIO,
        supportedExtensions = setOf("png", "jpg", "jpeg", "webp", "heic", "heif", "pdf", "txt", "csv"),
        outputExtension = "png"
    ),

    // ========================
    // PDF CONVERSIONS
    // ========================
    PDF_TO_PNG(
        titleRes = R.string.tool_pdf_to_png_title,
        badgeRes = R.string.tool_pdf_to_png_badge,
        subtitleRes = R.string.tool_pdf_to_png_subtitle,
        ctaLabelRes = R.string.tool_pdf_to_png_cta,
        resultHeadlineRes = R.string.tool_pdf_to_png_result,
        mode = MeldMode.CONVERT,
        category = MeldCategory.PDF_DOCS,
        supportedExtensions = setOf("pdf"),
        outputExtension = "png"
    ),
    PDF_TO_JPG(
        titleRes = R.string.tool_pdf_to_jpg_title,
        badgeRes = R.string.tool_pdf_to_jpg_badge,
        subtitleRes = R.string.tool_pdf_to_jpg_subtitle,
        ctaLabelRes = R.string.tool_pdf_to_jpg_cta,
        resultHeadlineRes = R.string.tool_pdf_to_jpg_result,
        mode = MeldMode.CONVERT,
        category = MeldCategory.PDF_DOCS,
        supportedExtensions = setOf("pdf"),
        outputExtension = "jpg"
    ),
    PDF_TO_MD(
        titleRes = R.string.tool_pdf_to_md_title,
        badgeRes = R.string.tool_pdf_to_md_badge,
        subtitleRes = R.string.tool_pdf_to_md_subtitle,
        ctaLabelRes = R.string.tool_pdf_to_md_cta,
        resultHeadlineRes = R.string.tool_pdf_to_md_result,
        mode = MeldMode.CONVERT,
        category = MeldCategory.PDF_DOCS,
        supportedExtensions = setOf("pdf"),
        outputExtension = "md"
    ),
    PDF_TO_HTML(
        titleRes = R.string.tool_pdf_to_html_title,
        badgeRes = R.string.tool_pdf_to_html_badge,
        subtitleRes = R.string.tool_pdf_to_html_subtitle,
        ctaLabelRes = R.string.tool_pdf_to_html_cta,
        resultHeadlineRes = R.string.tool_pdf_to_html_result,
        mode = MeldMode.CONVERT,
        category = MeldCategory.PDF_DOCS,
        supportedExtensions = setOf("pdf"),
        outputExtension = "html"
    ),
    PDF_TO_DOCX(
        titleRes = R.string.tool_pdf_to_docx_title,
        badgeRes = R.string.tool_pdf_to_docx_badge,
        subtitleRes = R.string.tool_pdf_to_docx_subtitle,
        ctaLabelRes = R.string.tool_pdf_to_docx_cta,
        resultHeadlineRes = R.string.tool_pdf_to_docx_result,
        mode = MeldMode.CONVERT,
        category = MeldCategory.PDF_DOCS,
        supportedExtensions = setOf("pdf"),
        outputExtension = "docx"
    ),
    PDF_TO_TXT(
        titleRes = R.string.tool_pdf_to_txt_title,
        badgeRes = R.string.tool_pdf_to_txt_badge,
        subtitleRes = R.string.tool_pdf_to_txt_subtitle,
        ctaLabelRes = R.string.tool_pdf_to_txt_cta,
        resultHeadlineRes = R.string.tool_pdf_to_txt_result,
        mode = MeldMode.CONVERT,
        category = MeldCategory.PDF_DOCS,
        supportedExtensions = setOf("pdf"),
        outputExtension = "txt"
    ),

    // ========================
    // PDF STUDIO TOOLS
    // ========================
    COMPRESS_PDF(
        titleRes = R.string.tool_compress_pdf_title,
        badgeRes = R.string.tool_compress_pdf_badge,
        subtitleRes = R.string.tool_compress_pdf_subtitle,
        ctaLabelRes = R.string.tool_compress_pdf_cta,
        resultHeadlineRes = R.string.tool_compress_pdf_result,
        mode = MeldMode.TOOLS,
        category = MeldCategory.PDF_DOCS,
        supportedExtensions = setOf("pdf"),
        outputExtension = "pdf"
    ),
    HANDOUT(
        titleRes = R.string.tool_handout_title,
        badgeRes = R.string.tool_handout_badge,
        subtitleRes = R.string.tool_handout_subtitle,
        ctaLabelRes = R.string.tool_handout_cta,
        resultHeadlineRes = R.string.tool_handout_result,
        mode = MeldMode.TOOLS,
        category = MeldCategory.PDF_DOCS,
        supportedExtensions = setOf("pdf"),
        outputExtension = "pdf"
    ),
    PDF_EXTRACT(
        titleRes = R.string.tool_pdf_extract_title,
        badgeRes = R.string.tool_pdf_extract_badge,
        subtitleRes = R.string.tool_pdf_extract_subtitle,
        ctaLabelRes = R.string.tool_pdf_extract_cta,
        resultHeadlineRes = R.string.tool_pdf_extract_result,
        mode = MeldMode.TOOLS,
        category = MeldCategory.PDF_DOCS,
        supportedExtensions = setOf("pdf"),
        outputExtension = "pdf"
    ),
    LOCK_STAMP(
        titleRes = R.string.tool_lock_stamp_title,
        badgeRes = R.string.tool_lock_stamp_badge,
        subtitleRes = R.string.tool_lock_stamp_subtitle,
        ctaLabelRes = R.string.tool_lock_stamp_cta,
        resultHeadlineRes = R.string.tool_lock_stamp_result,
        mode = MeldMode.TOOLS,
        category = MeldCategory.PDF_DOCS,
        supportedExtensions = setOf("pdf"),
        outputExtension = "pdf"
    ),
    REDACT(
        titleRes = R.string.tool_redact_title,
        badgeRes = R.string.tool_redact_badge,
        subtitleRes = R.string.tool_redact_subtitle,
        ctaLabelRes = R.string.tool_redact_cta,
        resultHeadlineRes = R.string.tool_redact_result,
        mode = MeldMode.TOOLS,
        category = MeldCategory.PDF_DOCS,
        supportedExtensions = setOf("pdf"),
        outputExtension = "pdf"
    ),
    PDF_MERGE(
        titleRes = R.string.tool_pdf_merge_title,
        badgeRes = R.string.tool_pdf_merge_badge,
        subtitleRes = R.string.tool_pdf_merge_subtitle,
        ctaLabelRes = R.string.tool_pdf_merge_cta,
        resultHeadlineRes = R.string.tool_pdf_merge_result,
        mode = MeldMode.TOOLS,
        category = MeldCategory.PDF_DOCS,
        supportedExtensions = setOf("pdf"),
        outputExtension = "pdf"
    ),
    STRIP_PDF_META(
        titleRes = R.string.tool_strip_pdf_meta_title,
        badgeRes = R.string.tool_strip_pdf_meta_badge,
        subtitleRes = R.string.tool_strip_pdf_meta_subtitle,
        ctaLabelRes = R.string.tool_strip_pdf_meta_cta,
        resultHeadlineRes = R.string.tool_strip_pdf_meta_result,
        mode = MeldMode.TOOLS,
        category = MeldCategory.PDF_DOCS,
        supportedExtensions = setOf("pdf"),
        outputExtension = "pdf"
    ),
    PDF_ORGANIZE(
        titleRes = R.string.tool_pdf_organize_title,
        badgeRes = R.string.tool_pdf_organize_badge,
        subtitleRes = R.string.tool_pdf_organize_subtitle,
        ctaLabelRes = R.string.tool_pdf_organize_cta,
        resultHeadlineRes = R.string.tool_pdf_organize_result,
        mode = MeldMode.TOOLS,
        category = MeldCategory.PDF_DOCS,
        supportedExtensions = setOf("pdf"),
        outputExtension = "pdf"
    ),
    SIGN_PDF(
        titleRes = R.string.tool_sign_pdf_title,
        badgeRes = R.string.tool_sign_pdf_badge,
        subtitleRes = R.string.tool_sign_pdf_subtitle,
        ctaLabelRes = R.string.tool_sign_pdf_cta,
        resultHeadlineRes = R.string.tool_sign_pdf_result,
        mode = MeldMode.TOOLS,
        category = MeldCategory.PDF_DOCS,
        supportedExtensions = setOf("pdf"),
        outputExtension = "pdf"
    ),

    // ========================
    // AUDIO, TABLES & ARCHIVE
    // ========================
    VISUALIZE(
        titleRes = R.string.tool_visualize_title,
        badgeRes = R.string.tool_visualize_badge,
        subtitleRes = R.string.tool_visualize_subtitle,
        ctaLabelRes = R.string.tool_visualize_cta,
        resultHeadlineRes = R.string.tool_visualize_result,
        mode = MeldMode.TOOLS,
        category = MeldCategory.AUDIO_VIDEO,
        supportedExtensions = setOf("wav", "pcm", "mp3", "m4a", "aac", "mp4", "ogg"),
        outputExtension = "png"
    ),
    SPEED_2X(
        titleRes = R.string.tool_speed_2x_title,
        badgeRes = R.string.tool_speed_2x_badge,
        subtitleRes = R.string.tool_speed_2x_subtitle,
        ctaLabelRes = R.string.tool_speed_2x_cta,
        resultHeadlineRes = R.string.tool_speed_2x_result,
        mode = MeldMode.TOOLS,
        category = MeldCategory.AUDIO_VIDEO,
        supportedExtensions = setOf("wav", "pcm", "mp3", "m4a", "aac", "mp4", "ogg"),
        outputExtension = "wav"
    ),
    SHEET_TO_PDF(
        titleRes = R.string.tool_sheet_to_pdf_title,
        badgeRes = R.string.tool_sheet_to_pdf_badge,
        subtitleRes = R.string.tool_sheet_to_pdf_subtitle,
        ctaLabelRes = R.string.tool_sheet_to_pdf_cta,
        resultHeadlineRes = R.string.tool_sheet_to_pdf_result,
        mode = MeldMode.CONVERT,
        category = MeldCategory.DATA_TABLES,
        supportedExtensions = setOf("csv", "tsv", "txt", "xlsx"),
        outputExtension = "pdf"
    ),
    SHEET_TO_MD(
        titleRes = R.string.tool_sheet_to_md_title,
        badgeRes = R.string.tool_sheet_to_md_badge,
        subtitleRes = R.string.tool_sheet_to_md_subtitle,
        ctaLabelRes = R.string.tool_sheet_to_md_cta,
        resultHeadlineRes = R.string.tool_sheet_to_md_result,
        mode = MeldMode.CONVERT,
        category = MeldCategory.DATA_TABLES,
        supportedExtensions = setOf("csv", "tsv", "txt", "xlsx"),
        outputExtension = "md"
    ),
    TABLE_CONVERT(
        titleRes = R.string.tool_table_convert_title,
        badgeRes = R.string.tool_table_convert_badge,
        subtitleRes = R.string.tool_table_convert_subtitle,
        ctaLabelRes = R.string.tool_table_convert_cta,
        resultHeadlineRes = R.string.tool_table_convert_result,
        mode = MeldMode.CONVERT,
        category = MeldCategory.DATA_TABLES,
        supportedExtensions = setOf("csv", "tsv", "txt", "xlsx"),
        outputExtension = "json"
    ),
    PACK_ZIP(
        titleRes = R.string.tool_pack_zip_title,
        badgeRes = R.string.tool_pack_zip_badge,
        subtitleRes = R.string.tool_pack_zip_subtitle,
        ctaLabelRes = R.string.tool_pack_zip_cta,
        resultHeadlineRes = R.string.tool_pack_zip_result,
        mode = MeldMode.TOOLS,
        category = MeldCategory.DATA_TABLES,
        supportedExtensions = setOf("pdf", "pptx", "xlsx", "png", "jpg", "jpeg", "webp", "heic", "heif", "csv", "txt", "wav", "json", "md", "zip"),
        outputExtension = "zip"
    ),
    UNZIP(
        titleRes = R.string.tool_unzip_title,
        badgeRes = R.string.tool_unzip_badge,
        subtitleRes = R.string.tool_unzip_subtitle,
        ctaLabelRes = R.string.tool_unzip_cta,
        resultHeadlineRes = R.string.tool_unzip_result,
        mode = MeldMode.TOOLS,
        category = MeldCategory.DATA_TABLES,
        supportedExtensions = setOf("zip"),
        outputExtension = "txt"
    ),

    // ========================
    // PPTX & SLIDES STUDIO
    // ========================
    WORD_TO_PDF(
        titleRes = R.string.tool_word_to_pdf_title,
        badgeRes = R.string.tool_word_to_pdf_badge,
        subtitleRes = R.string.tool_word_to_pdf_subtitle,
        ctaLabelRes = R.string.tool_word_to_pdf_cta,
        resultHeadlineRes = R.string.tool_word_to_pdf_result,
        mode = MeldMode.CONVERT,
        category = MeldCategory.PDF_DOCS,
        supportedExtensions = setOf("docx"),
        outputExtension = "pdf"
    ),
    PPTX_TO_PDF(
        titleRes = R.string.tool_pptx_to_pdf_title,
        badgeRes = R.string.tool_pptx_to_pdf_badge,
        subtitleRes = R.string.tool_pptx_to_pdf_subtitle,
        ctaLabelRes = R.string.tool_pptx_to_pdf_cta,
        resultHeadlineRes = R.string.tool_pptx_to_pdf_result,
        mode = MeldMode.CONVERT,
        category = MeldCategory.SLIDES,
        supportedExtensions = setOf("pptx"),
        outputExtension = "pdf"
    ),
    PPTX_TO_PNG(
        titleRes = R.string.tool_pptx_to_png_title,
        badgeRes = R.string.tool_pptx_to_png_badge,
        subtitleRes = R.string.tool_pptx_to_png_subtitle,
        ctaLabelRes = R.string.tool_pptx_to_png_cta,
        resultHeadlineRes = R.string.tool_pptx_to_png_result,
        mode = MeldMode.CONVERT,
        category = MeldCategory.SLIDES,
        supportedExtensions = setOf("pptx"),
        outputExtension = "png"
    ),
    PPTX_TO_JPG(
        titleRes = R.string.tool_pptx_to_jpg_title,
        badgeRes = R.string.tool_pptx_to_jpg_badge,
        subtitleRes = R.string.tool_pptx_to_jpg_subtitle,
        ctaLabelRes = R.string.tool_pptx_to_jpg_cta,
        resultHeadlineRes = R.string.tool_pptx_to_jpg_result,
        mode = MeldMode.CONVERT,
        category = MeldCategory.SLIDES,
        supportedExtensions = setOf("pptx"),
        outputExtension = "jpg"
    ),
    PPTX_TO_HTML(
        titleRes = R.string.tool_pptx_to_html_title,
        badgeRes = R.string.tool_pptx_to_html_badge,
        subtitleRes = R.string.tool_pptx_to_html_subtitle,
        ctaLabelRes = R.string.tool_pptx_to_html_cta,
        resultHeadlineRes = R.string.tool_pptx_to_html_result,
        mode = MeldMode.CONVERT,
        category = MeldCategory.SLIDES,
        supportedExtensions = setOf("pptx"),
        outputExtension = "html"
    ),
    PPTX_TO_DOCX(
        titleRes = R.string.tool_pptx_to_docx_title,
        badgeRes = R.string.tool_pptx_to_docx_badge,
        subtitleRes = R.string.tool_pptx_to_docx_subtitle,
        ctaLabelRes = R.string.tool_pptx_to_docx_cta,
        resultHeadlineRes = R.string.tool_pptx_to_docx_result,
        mode = MeldMode.CONVERT,
        category = MeldCategory.SLIDES,
        supportedExtensions = setOf("pptx"),
        outputExtension = "docx"
    ),
    PPTX_TO_MD(
        titleRes = R.string.tool_pptx_to_md_title,
        badgeRes = R.string.tool_pptx_to_md_badge,
        subtitleRes = R.string.tool_pptx_to_md_subtitle,
        ctaLabelRes = R.string.tool_pptx_to_md_cta,
        resultHeadlineRes = R.string.tool_pptx_to_md_result,
        mode = MeldMode.CONVERT,
        category = MeldCategory.SLIDES,
        supportedExtensions = setOf("pptx"),
        outputExtension = "md"
    ),
    PPTX_TO_TXT(
        titleRes = R.string.tool_pptx_to_txt_title,
        badgeRes = R.string.tool_pptx_to_txt_badge,
        subtitleRes = R.string.tool_pptx_to_txt_subtitle,
        ctaLabelRes = R.string.tool_pptx_to_txt_cta,
        resultHeadlineRes = R.string.tool_pptx_to_txt_result,
        mode = MeldMode.CONVERT,
        category = MeldCategory.SLIDES,
        supportedExtensions = setOf("pptx"),
        outputExtension = "txt"
    ),
    PPTX_HANDOUT(
        titleRes = R.string.tool_pptx_handout_title,
        badgeRes = R.string.tool_pptx_handout_badge,
        subtitleRes = R.string.tool_pptx_handout_subtitle,
        ctaLabelRes = R.string.tool_pptx_handout_cta,
        resultHeadlineRes = R.string.tool_pptx_handout_result,
        mode = MeldMode.TOOLS,
        category = MeldCategory.SLIDES,
        supportedExtensions = setOf("pptx"),
        outputExtension = "pdf"
    ),
    PPTX_SANITIZE(
        titleRes = R.string.tool_pptx_sanitize_title,
        badgeRes = R.string.tool_pptx_sanitize_badge,
        subtitleRes = R.string.tool_pptx_sanitize_subtitle,
        ctaLabelRes = R.string.tool_pptx_sanitize_cta,
        resultHeadlineRes = R.string.tool_pptx_sanitize_result,
        mode = MeldMode.TOOLS,
        category = MeldCategory.SLIDES,
        supportedExtensions = setOf("pptx"),
        outputExtension = "pptx"
    );

    val supportsBatchQueue: Boolean
        get() = this == PDF_MERGE || this == COLLAGE || this == PACK_ZIP || this == IMG_TO_PDF

    val maxBatchCount: Int
        get() = when (this) {
            COLLAGE -> 9
            PDF_MERGE, PACK_ZIP, IMG_TO_PDF -> 12
            else -> 1
        }

    fun acceptsExtension(ext: String): Boolean {
        val clean = ext.lowercase().trimStart('.')
        return clean.isNotEmpty() && supportedExtensions.contains(clean)
    }

    fun matchesQuery(
        normalizedQuery: String,
        title: String,
        subtitle: String,
        badge: String
    ): Boolean {
        val q = normalizedQuery.trim().lowercase(Locale.ROOT)
        if (q.isEmpty()) return true

        val titleLower = title.lowercase(Locale.ROOT)
        val subtitleLower = subtitle.lowercase(Locale.ROOT)
        val badgeLower = badge.lowercase(Locale.ROOT)
        if (titleLower.contains(q) || subtitleLower.contains(q) || badgeLower.contains(q)) {
            return true
        }

        val tokens = q.split(WHITESPACE_REGEX).filter { it.isNotEmpty() }
        if (tokens.isEmpty()) return true
        return tokens.all { token ->
            matchesSingleToken(token, titleLower, subtitleLower, badgeLower)
        }
    }

    private fun matchesSingleToken(
        token: String,
        titleLower: String,
        subtitleLower: String,
        badgeLower: String
    ): Boolean {
        if (titleLower.contains(token) || subtitleLower.contains(token) || badgeLower.contains(token)) {
            return true
        }
        val cleanExt = token.trimStart('.')
        if (cleanExt.isEmpty()) return false
        if (outputExtension.lowercase(Locale.ROOT).contains(cleanExt)) return true
        if (supportedExtensions.any { it.lowercase(Locale.ROOT).contains(cleanExt) }) return true
        return searchKeywords().any { it.contains(cleanExt) }
    }

    private fun searchKeywords(): Set<String> = when (this) {
        IMG_TO_JPG -> setOf("jpg", "jpeg", "heic", "heif", "image", "photo")
        IMG_TO_PNG -> setOf("png", "heic", "heif", "image", "photo")
        IMG_TO_WEBP -> setOf("webp", "heic", "heif", "image", "photo")
        IMG_TO_BMP -> setOf("bmp", "bitmap", "heic", "heif", "image", "photo")
        IMG_TO_TIFF -> setOf("tiff", "tif", "heic", "heif", "image", "photo")
        IMG_TO_PDF -> setOf("pdf", "image", "photo", "heic", "heif", "merge", "combine")
        REMOVE_BG -> setOf("bg", "background", "transparent", "alpha", "cutout", "image", "photo", "heic", "heif")
        COMPRESS -> setOf("compress", "shrink", "kb", "size", "image", "photo", "heic", "heif")
        RESIZE_IMAGE -> setOf("resize", "scale", "shrink", "frame", "border", "image", "photo", "heic", "heif")
        COLLAGE -> setOf("collage", "grid", "combine", "merge", "image", "photo", "heic", "heif")
        STRIP_EXIF -> setOf("exif", "metadata", "gps", "privacy", "sanitize", "image", "photo", "heic", "heif")
        SCAN_QR -> setOf("qr", "barcode", "link", "url", "scan")
        PDF_TO_PNG -> setOf("pdf", "png", "image", "zip")
        PDF_TO_JPG -> setOf("pdf", "jpg", "jpeg", "image", "zip")
        PDF_TO_MD -> setOf("pdf", "md", "markdown")
        PDF_TO_HTML -> setOf("pdf", "html", "html5", "web")
        PDF_TO_DOCX -> setOf("pdf", "word", "docx", "doc")
        PDF_TO_TXT -> setOf("pdf", "txt", "text")
        COMPRESS_PDF -> setOf("pdf", "compress", "shrink", "kb", "size")
        HANDOUT -> setOf("pdf", "handout", "slides", "notes")
        PDF_EXTRACT -> setOf("pdf", "split", "extract", "pages")
        LOCK_STAMP -> setOf("pdf", "watermark", "stamp", "lock")
        REDACT -> setOf("pdf", "redact", "sanitize", "privacy", "flatten")
        PDF_MERGE -> setOf("pdf", "merge", "combine", "join")
        STRIP_PDF_META -> setOf("pdf", "sanitize", "metadata", "exif", "privacy")
        PDF_ORGANIZE -> setOf("pdf", "organize", "reorder", "rotate", "delete", "pages", "arrange")
        SIGN_PDF -> setOf("pdf", "sign", "signature", "initials", "approve")
        VISUALIZE -> setOf("audio", "wav", "waveform", "sound", "png")
        SPEED_2X -> setOf("audio", "wav", "speed", "2x", "sound")
        SHEET_TO_PDF -> setOf("csv", "tsv", "xlsx", "excel", "table", "spreadsheet", "pdf")
        SHEET_TO_MD -> setOf("csv", "tsv", "xlsx", "excel", "table", "spreadsheet", "md", "markdown")
        TABLE_CONVERT -> setOf("csv", "tsv", "xlsx", "excel", "table", "spreadsheet", "json")
        PACK_ZIP -> setOf("zip", "archive", "compress", "pack", "bundle")
        UNZIP -> setOf("zip", "unzip", "extract", "archive", "unpack", "decompress")
        WORD_TO_PDF -> setOf("word", "docx", "pdf")
        PPTX_TO_PDF -> setOf("ppt", "pptx", "slides", "powerpoint", "pdf")
        PPTX_TO_PNG -> setOf("ppt", "pptx", "slides", "powerpoint", "png", "image", "zip")
        PPTX_TO_JPG -> setOf("ppt", "pptx", "slides", "powerpoint", "jpg", "jpeg", "image", "zip")
        PPTX_TO_HTML -> setOf("ppt", "pptx", "slides", "powerpoint", "html", "html5", "web")
        PPTX_TO_DOCX -> setOf("ppt", "pptx", "slides", "powerpoint", "word", "docx", "doc")
        PPTX_TO_MD -> setOf("ppt", "pptx", "slides", "powerpoint", "md", "markdown")
        PPTX_TO_TXT -> setOf("ppt", "pptx", "slides", "powerpoint", "txt", "text")
        PPTX_HANDOUT -> setOf("ppt", "pptx", "slides", "powerpoint", "handout", "pdf")
        PPTX_SANITIZE -> setOf("ppt", "pptx", "slides", "powerpoint", "sanitize", "metadata")
    }

    fun followUpTools(actualExtension: String = outputExtension): List<MeldToolId> =
        when (actualExtension.lowercase().trimStart('.')) {
            "pdf" -> listOf(COMPRESS_PDF, PDF_ORGANIZE, SIGN_PDF, PDF_EXTRACT, LOCK_STAMP).filter { it != this }.take(3)
            "pptx" -> listOf(PPTX_TO_PDF, PPTX_HANDOUT, PPTX_TO_MD).filter { it != this }
            "png", "jpg", "jpeg", "webp", "heic", "heif" -> listOf(IMG_TO_JPG, COMPRESS, IMG_TO_PDF).filter { it != this }
            "zip" -> listOf(UNZIP).filter { it != this }
            else -> listOf(PACK_ZIP).filter { it != this }
        }

    private companion object {
        val WHITESPACE_REGEX = Regex("\\s+")
    }
}

data class RedactionRect(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
    val label: String = ""
)

data class PdfOrganizePageSpec(
    val originalPage1Based: Int,
    val rotationDeg: Int = 0
)

data class SignaturePoint(
    val x: Float,
    val y: Float
)

data class SignatureStroke(
    val points: List<SignaturePoint>
)

enum class SignaturePlacement(
    @StringRes val labelRes: Int,
    val leftNorm: Float,
    val topNorm: Float,
    val widthNorm: Float,
    val heightNorm: Float
) {
    BOTTOM_RIGHT(R.string.sign_place_bottom_right, 0.56f, 0.80f, 0.34f, 0.11f),
    BOTTOM_CENTER(R.string.sign_place_bottom_center, 0.33f, 0.80f, 0.34f, 0.11f),
    BOTTOM_LEFT(R.string.sign_place_bottom_left, 0.10f, 0.80f, 0.34f, 0.11f)
}

enum class ProgressUnit {
    PAGE,
    SLIDE,
    PHOTO,
    PDF_FILE,
    ARCHIVE_FILE
}

data class ProcessingProgress(
    val current: Int,
    val total: Int,
    val unit: ProgressUnit = ProgressUnit.PAGE
) {
    val fraction: Float
        get() = if (total <= 0) 0f else (current.toFloat() / total.toFloat()).coerceIn(0f, 1f)
}

data class ToolOptions(
    val targetKb: Int = 40,
    val resizePercent: Int = 75,
    val addStudioFrame: Boolean = true,
    val stampText: String = "CONFIDENTIAL • MELD VERIFIED",
    val stampPassword: String = "",
    val handoutPagesPerSheet: Int = 3,
    val qrPayloadText: String = "https://github.com/meld-app",
    val pageRangeStart: Int = 1,
    val pageRangeEnd: Int = 2,
    val pdfImageAllPages: Boolean = true,
    val pdfImagePage: Int = 1,
    val pptxImageAllSlides: Boolean = true,
    val pptxImageSlide: Int = 1,
    val chromaTolerance: Int = 42,
    val selectedZipEntry: String? = null,
    val organizePages: List<PdfOrganizePageSpec> = emptyList(),
    val signatureStrokes: List<SignatureStroke> = emptyList(),
    val signatureTypedName: String = "",
    val signatureTargetPage: Int = 1,
    val signatureAllPages: Boolean = false,
    val signaturePlacement: SignaturePlacement = SignaturePlacement.BOTTOM_RIGHT,
    val redactTargetPage: Int = 1,
    val redactAllPages: Boolean = true,
    val redactionZones: List<RedactionRect> = listOf(
        RedactionRect(0.10f, 0.24f, 0.90f, 0.34f)
    )
)

data class SelectedFileInfo(
    val file: File,
    val displayName: String,
    val extension: String,
    val sizeBytes: Long,
    val pageCount: Int? = null,
    val slideCount: Int? = null
) {
    val cleanTitle: String
        get() = displayName
            .substringBeforeLast('.')
            .removePrefix("MELD_")
            .removeSuffix("_4Pages")
            .removeSuffix("_3Slides")
            .replace('_', ' ')
            .ifBlank { displayName }

    val formattedSize: String
        get() = formatByteCount(sizeBytes)

    @Composable
    fun localizedMetaLine(): String = when {
        slideCount != null && slideCount > 0 -> {
            val slidesLabel = pluralStringResource(R.plurals.file_slide_count, slideCount, slideCount)
            stringResource(R.string.file_meta_pages_size, slidesLabel, formattedSize)
        }
        pageCount != null && pageCount > 0 -> {
            val pagesLabel = pluralStringResource(R.plurals.file_page_count, pageCount, pageCount)
            stringResource(R.string.file_meta_pages_size, pagesLabel, formattedSize)
        }
        else -> stringResource(R.string.file_meta_ext_size, extension.uppercase(), formattedSize)
    }

    val formattedMetaLine: String
        get() = when {
            slideCount != null && slideCount > 0 ->
                "$slideCount slide${if (slideCount == 1) "" else "s"} · $formattedSize"
            pageCount != null && pageCount > 0 ->
                "$pageCount page${if (pageCount == 1) "" else "s"} · $formattedSize"
            else -> "${extension.uppercase()} · $formattedSize"
        }

    companion object {
        fun formatByteCount(bytes: Long): String {
            if (bytes < 1024) return "$bytes B"
            val kb = bytes / 1024.0
            if (kb < 1024) return String.format(Locale.US, "%.1f KB", kb)
            val mb = kb / 1024.0
            return String.format(Locale.US, "%.2f MB", mb)
        }
    }
}

data class ConversionResult(
    val tool: MeldToolId,
    val outputFile: File,
    val inputSizeBytes: Long,
    val outputSizeBytes: Long,
    val summary: String,
    val durationMs: Long,
    val createdAtEpochMs: Long = System.currentTimeMillis()
) {
    companion object {
        const val MAX_RECENT_ITEMS = 12
        private val INVALID_FILENAME_CHARS = Regex("[\\\\/:*?\"<>|\\x00-\\x1F]")

        fun sanitizeOutputBaseName(raw: String): String {
            val cleaned = raw.trim()
                .replace(INVALID_FILENAME_CHARS, "_")
                .replace(Regex("\\s+"), "_")
                .trim('.', ' ', '_')
            return cleaned.take(80)
        }

        fun serializeList(results: List<ConversionResult>): String {
            return results.take(MAX_RECENT_ITEMS).joinToString("\n") { item ->
                val encodedSummary = Base64.getEncoder().withoutPadding()
                    .encodeToString(item.summary.toByteArray(Charsets.UTF_8))
                listOf(
                    item.tool.name,
                    item.outputFile.absolutePath.replace("\n", ""),
                    item.inputSizeBytes.toString(),
                    item.outputSizeBytes.toString(),
                    item.durationMs.toString(),
                    item.createdAtEpochMs.toString(),
                    encodedSummary
                ).joinToString("|")
            }
        }

        fun deserializeList(raw: String?): List<ConversionResult> {
            if (raw.isNullOrBlank()) return emptyList()
            val out = mutableListOf<ConversionResult>()
            val seenPaths = HashSet<String>()
            for (line in raw.lineSequence()) {
                if (line.isBlank()) continue
                val parts = line.split('|')
                if (parts.size < 7) continue
                val tool = MeldToolId.entries.firstOrNull { it.name == parts[0] } ?: continue
                val file = File(parts[1])
                if (!file.isFile || file.length() <= 0L) continue
                if (!seenPaths.add(file.absolutePath)) continue
                val inBytes = parts[2].toLongOrNull() ?: continue
                val outBytes = parts[3].toLongOrNull() ?: continue
                val duration = parts[4].toLongOrNull() ?: continue
                val createdAt = parts[5].toLongOrNull() ?: System.currentTimeMillis()
                val summary = runCatching {
                    String(Base64.getDecoder().decode(parts[6]), Charsets.UTF_8)
                }.getOrDefault("")
                out.add(
                    ConversionResult(
                        tool = tool,
                        outputFile = file,
                        inputSizeBytes = inBytes,
                        outputSizeBytes = outBytes,
                        summary = summary,
                        durationMs = duration,
                        createdAtEpochMs = createdAt
                    )
                )
                if (out.size >= MAX_RECENT_ITEMS) break
            }
            return out
        }
    }
}

data class HomeLayoutConfig(
    val isCustom: Boolean = false,
    val quickTools: List<MeldToolId> = DEFAULT_QUICK_TOOLS,
    val gridTools: List<MeldToolId> = DEFAULT_GRID_TOOLS
) {
    fun resolveQuickTools(ext: String): Triple<MeldToolId, MeldToolId, MeldToolId> {
        if (isCustom) {
            val q = normalized().quickTools
            return Triple(q[0], q[1], q[2])
        }
        return defaultQuickTripleForExtension(ext)
    }

    fun resolveGridTools(ext: String, defaultMaxCount: Int): List<MeldToolId> {
        if (isCustom) {
            return normalized().gridTools
        }
        return defaultGridToolsForExtension(ext, defaultMaxCount)
    }

    fun materializeForEditing(ext: String, defaultMaxCount: Int = 4): HomeLayoutConfig {
        if (isCustom) return normalized()
        val triple = defaultQuickTripleForExtension(ext)
        val initialQuick = listOf(triple.first, triple.second, triple.third)
        val initialGrid = defaultGridToolsForExtension(ext, defaultMaxCount)
        return HomeLayoutConfig(
            isCustom = false,
            quickTools = initialQuick,
            gridTools = initialGrid
        ).normalized()
    }

    fun swapQuickTool(slotIndex: Int, newTool: MeldToolId, currentExt: String = "pdf"): HomeLayoutConfig {
        val base = materializeForEditing(currentExt)
        if (slotIndex !in 0..2) return base.copy(isCustom = true)
        val updatedQuick = base.quickTools.toMutableList()
        val updatedGrid = base.gridTools.toMutableList()
        val oldTool = updatedQuick[slotIndex]
        if (oldTool == newTool) return base.copy(isCustom = true)

        val otherQuickIdx = updatedQuick.indexOf(newTool)
        val existingGridIdx = updatedGrid.indexOf(newTool)
        when {
            otherQuickIdx >= 0 -> {
                updatedQuick[otherQuickIdx] = oldTool
                updatedQuick[slotIndex] = newTool
            }
            existingGridIdx >= 0 -> {
                updatedGrid[existingGridIdx] = oldTool
                updatedQuick[slotIndex] = newTool
            }
            else -> {
                updatedQuick[slotIndex] = newTool
            }
        }
        return HomeLayoutConfig(
            isCustom = true,
            quickTools = updatedQuick,
            gridTools = updatedGrid
        ).normalized()
    }

    fun moveQuickTool(index: Int, delta: Int, currentExt: String = "pdf"): HomeLayoutConfig {
        val base = materializeForEditing(currentExt)
        val updated = swapAdjacentOrClamped(base.quickTools, index, delta) ?: return base.copy(isCustom = true)
        return base.copy(isCustom = true, quickTools = updated).normalized()
    }

    fun swapGridTool(slotIndex: Int, newTool: MeldToolId, currentExt: String = "pdf"): HomeLayoutConfig {
        val base = materializeForEditing(currentExt)
        if (slotIndex !in base.gridTools.indices) return base.copy(isCustom = true)
        val updatedQuick = base.quickTools.toMutableList()
        val updatedGrid = base.gridTools.toMutableList()
        val oldTool = updatedGrid[slotIndex]
        if (oldTool == newTool) return base.copy(isCustom = true)

        val quickIdx = updatedQuick.indexOf(newTool)
        val otherGridIdx = updatedGrid.indexOf(newTool)
        when {
            quickIdx >= 0 -> {
                updatedQuick[quickIdx] = oldTool
                updatedGrid[slotIndex] = newTool
            }
            otherGridIdx >= 0 -> {
                updatedGrid[otherGridIdx] = oldTool
                updatedGrid[slotIndex] = newTool
            }
            else -> {
                updatedGrid[slotIndex] = newTool
            }
        }
        return HomeLayoutConfig(
            isCustom = true,
            quickTools = updatedQuick,
            gridTools = updatedGrid
        ).normalized()
    }

    fun moveGridTool(index: Int, delta: Int, currentExt: String = "pdf"): HomeLayoutConfig {
        val base = materializeForEditing(currentExt)
        val updated = swapAdjacentOrClamped(base.gridTools, index, delta) ?: return base.copy(isCustom = true)
        return base.copy(isCustom = true, gridTools = updated).normalized()
    }

    fun addGridTool(tool: MeldToolId, currentExt: String = "pdf"): HomeLayoutConfig {
        val base = materializeForEditing(currentExt)
        if (tool in base.quickTools || tool in base.gridTools || base.gridTools.size >= MAX_HOME_GRID_TOOLS) {
            return base.copy(isCustom = true)
        }
        return base.copy(
            isCustom = true,
            gridTools = base.gridTools + tool
        ).normalized()
    }

    fun removeGridTool(tool: MeldToolId, currentExt: String = "pdf"): HomeLayoutConfig {
        val base = materializeForEditing(currentExt)
        return base.copy(
            isCustom = true,
            gridTools = base.gridTools.filterNot { it == tool }
        ).normalized()
    }

    private fun normalized(): HomeLayoutConfig {
        val distinctQuick = quickTools.distinct().take(3).toMutableList()
        for (fallback in DEFAULT_QUICK_TOOLS + MeldToolId.entries) {
            if (distinctQuick.size >= 3) break
            if (fallback !in distinctQuick) distinctQuick.add(fallback)
        }
        val quickSet = distinctQuick.toSet()
        val distinctGrid = gridTools
            .distinct()
            .filter { it !in quickSet }
            .take(MAX_HOME_GRID_TOOLS)
        return copy(quickTools = distinctQuick, gridTools = distinctGrid)
    }

    companion object {
        const val MAX_HOME_GRID_TOOLS = 8

        val DEFAULT_QUICK_TOOLS: List<MeldToolId> = listOf(
            MeldToolId.COMPRESS_PDF,
            MeldToolId.HANDOUT,
            MeldToolId.PDF_EXTRACT
        )

        val DEFAULT_GRID_TOOLS: List<MeldToolId> = listOf(
            MeldToolId.PDF_TO_PNG,
            MeldToolId.PDF_TO_JPG,
            MeldToolId.PDF_TO_MD,
            MeldToolId.PDF_TO_HTML
        )

        fun defaultQuickTripleForExtension(ext: String): Triple<MeldToolId, MeldToolId, MeldToolId> =
            when (ext.lowercase()) {
                "pptx" ->
                    Triple(MeldToolId.PPTX_TO_PDF, MeldToolId.PPTX_HANDOUT, MeldToolId.PPTX_SANITIZE)
                in setOf("png", "jpg", "jpeg", "webp", "bmp", "tiff", "tif", "heic", "heif") ->
                    Triple(MeldToolId.COMPRESS, MeldToolId.REMOVE_BG, MeldToolId.IMG_TO_PDF)
                in setOf("wav", "pcm", "mp3", "m4a", "aac", "mp4", "ogg") ->
                    Triple(MeldToolId.VISUALIZE, MeldToolId.SPEED_2X, MeldToolId.PACK_ZIP)
                in setOf("csv", "tsv", "txt", "xlsx") ->
                    Triple(MeldToolId.SHEET_TO_PDF, MeldToolId.SHEET_TO_MD, MeldToolId.TABLE_CONVERT)
                "zip" ->
                    Triple(MeldToolId.UNZIP, MeldToolId.PACK_ZIP, MeldToolId.SCAN_QR)
                else ->
                    Triple(MeldToolId.COMPRESS_PDF, MeldToolId.HANDOUT, MeldToolId.PDF_EXTRACT)
            }

        fun defaultGridToolsForExtension(ext: String, maxCount: Int): List<MeldToolId> {
            val triple = defaultQuickTripleForExtension(ext)
            val shown = setOf(triple.first, triple.second, triple.third)
            return MeldToolId.entries
                .filter { it.acceptsExtension(ext) && it !in shown && it != MeldToolId.SCAN_QR }
                .take(maxCount)
        }

        private fun swapAdjacentOrClamped(
            list: List<MeldToolId>,
            index: Int,
            delta: Int
        ): List<MeldToolId>? {
            if (index !in list.indices || delta == 0) return null
            val target = (index + delta).coerceIn(0, list.lastIndex)
            if (target == index) return null
            val mutable = list.toMutableList()
            val item = mutable[index]
            mutable[index] = mutable[target]
            mutable[target] = item
            return mutable
        }

        fun serializeTools(tools: List<MeldToolId>): String = tools.joinToString(",") { it.name }

        fun deserializeTools(raw: String?): List<MeldToolId> {
            if (raw.isNullOrBlank()) return emptyList()
            val seen = LinkedHashSet<MeldToolId>()
            raw.split(',').forEach { token ->
                val trimmed = token.trim()
                if (trimmed.isNotEmpty()) {
                    MeldToolId.entries.firstOrNull { it.name == trimmed }?.let { seen.add(it) }
                }
            }
            return seen.toList()
        }

        fun fromPreferences(isCustom: Boolean, quickCsv: String?, gridCsv: String?): HomeLayoutConfig {
            if (!isCustom) return HomeLayoutConfig()
            val quick = deserializeTools(quickCsv).ifEmpty { DEFAULT_QUICK_TOOLS }
            val grid = if (gridCsv != null) deserializeTools(gridCsv) else DEFAULT_GRID_TOOLS
            return HomeLayoutConfig(
                isCustom = true,
                quickTools = quick,
                gridTools = grid
            ).normalized()
        }
    }
}

enum class MeldThemeMode(@StringRes val labelRes: Int) {
    SYSTEM(R.string.theme_mode_system),
    LIGHT(R.string.theme_mode_light),
    DARK(R.string.theme_mode_dark);

    companion object {
        fun fromPref(raw: String?): MeldThemeMode =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: SYSTEM
    }
}

fun String.middleEllipsize(maxChars: Int = 34): String {
    val trimmed = trim()
    if (trimmed.length <= maxChars || maxChars < 7) return trimmed
    val head = ((maxChars - 1) * 2 / 3).coerceAtLeast(3)
    val tail = maxChars - 1 - head
    return trimmed.take(head) + "…" + trimmed.takeLast(tail)
}

fun String.bidiIsolate(): String = if (isEmpty()) this else "\u2068$this\u2069"

fun formatGroupedInt(value: Int): String = NumberFormat.getIntegerInstance().format(value)
