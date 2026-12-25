package app.meld.android.ui.screens

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.Compress
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.HideImage
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.Transform
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.ui.graphics.vector.ImageVector
import app.meld.android.model.MeldToolId

fun iconForTool(tool: MeldToolId): ImageVector = when (tool) {
    MeldToolId.IMG_TO_JPG,
    MeldToolId.IMG_TO_PNG,
    MeldToolId.IMG_TO_WEBP,
    MeldToolId.IMG_TO_BMP,
    MeldToolId.IMG_TO_TIFF -> Icons.Default.Transform
    MeldToolId.IMG_TO_PDF -> Icons.Default.PictureAsPdf
    MeldToolId.REMOVE_BG -> Icons.Default.AutoAwesome
    MeldToolId.COMPRESS, MeldToolId.COMPRESS_PDF -> Icons.Default.Compress
    MeldToolId.RESIZE_IMAGE -> Icons.Default.AspectRatio
    MeldToolId.COLLAGE -> Icons.Default.Collections
    MeldToolId.STRIP_EXIF -> Icons.Default.HideImage
    MeldToolId.SCAN_QR -> Icons.Default.QrCode2
    MeldToolId.PDF_TO_PNG, MeldToolId.PDF_TO_JPG -> Icons.Default.Image
    MeldToolId.PDF_TO_MD -> Icons.Default.Code
    MeldToolId.PDF_TO_HTML -> Icons.Default.Language
    MeldToolId.PDF_TO_DOCX -> Icons.Default.Description
    MeldToolId.PDF_TO_TXT -> Icons.Default.EditNote
    MeldToolId.HANDOUT -> Icons.Default.GridView
    MeldToolId.LOCK_STAMP -> Icons.Default.Lock
    MeldToolId.REDACT, MeldToolId.STRIP_PDF_META -> Icons.Default.VisibilityOff
    MeldToolId.PDF_ORGANIZE -> Icons.Default.SwapVert
    MeldToolId.SIGN_PDF -> Icons.Default.Draw
    MeldToolId.PDF_EXTRACT -> Icons.Default.ContentCut
    MeldToolId.PDF_MERGE -> Icons.Default.Layers
    MeldToolId.VISUALIZE -> Icons.Default.GraphicEq
    MeldToolId.SPEED_2X -> Icons.Default.FastForward
    MeldToolId.SHEET_TO_PDF -> Icons.Default.PictureAsPdf
    MeldToolId.SHEET_TO_MD, MeldToolId.TABLE_CONVERT -> Icons.Default.TableChart
    MeldToolId.PACK_ZIP -> Icons.Default.Archive
    MeldToolId.UNZIP -> Icons.Default.FolderOpen
    MeldToolId.WORD_TO_PDF -> Icons.Default.PictureAsPdf
    MeldToolId.PPTX_TO_PDF -> Icons.Default.PictureAsPdf
    MeldToolId.PPTX_TO_PNG, MeldToolId.PPTX_TO_JPG -> Icons.Default.Image
    MeldToolId.PPTX_TO_HTML -> Icons.Default.Language
    MeldToolId.PPTX_TO_DOCX -> Icons.Default.Description
    MeldToolId.PPTX_TO_MD -> Icons.Default.Code
    MeldToolId.PPTX_TO_TXT -> Icons.Default.EditNote
    MeldToolId.PPTX_HANDOUT -> Icons.Default.GridView
    MeldToolId.PPTX_SANITIZE -> Icons.Default.VisibilityOff
}
