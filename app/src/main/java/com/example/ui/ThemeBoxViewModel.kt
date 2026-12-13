package com.example.ui

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.ThemeDatabase
import com.example.data.model.ApplyTarget
import com.example.data.model.ClockStyle
import com.example.data.model.IconShape
import com.example.data.model.LauncherAppInfo
import com.example.data.model.ThemePack
import com.example.data.packageio.ExternalThemeManager
import com.example.data.repository.ThemeRepository
import com.example.data.system.PhoneThemeInstaller
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

class ThemeBoxViewModel(application: Application) : AndroidViewModel(application) {

    private val externalThemeManager = ExternalThemeManager(application)
    private val repository = ThemeRepository(
        themeDao = ThemeDatabase.getInstance(application).themeDao(),
        externalThemeManager = externalThemeManager
    )
    private val installer = PhoneThemeInstaller(application, externalThemeManager)

    val themes: StateFlow<List<ThemePack>> = repository.themes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeTheme: StateFlow<ThemePack?> = themes
        .map { list -> list.firstOrNull { it.isInstalled } ?: list.firstOrNull() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val _selectedCategory = MutableStateFlow("Tất cả")
    val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

    private val _launcherApps = MutableStateFlow<List<LauncherAppInfo>>(emptyList())
    val launcherApps: StateFlow<List<LauncherAppInfo>> = _launcherApps.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _pendingNavigateThemeId = MutableStateFlow<String?>(null)
    val pendingNavigateThemeId: StateFlow<String?> = _pendingNavigateThemeId.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
            _launcherApps.value = installer.loadInstalledLauncherApps()
        }
    }

    fun selectCategory(category: String) {
        _selectedCategory.value = category
    }

    fun observeTheme(themeId: String) = repository.observeTheme(themeId)

    fun resolveBundledDrawableRes(key: String?): Int? = repository.resolveBundledDrawableRes(key)

    fun loadCustomIcons(theme: ThemePack): List<File> = installer.loadCustomIcons(theme)

    fun importExternalUri(uri: Uri) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.importExternalTheme(uri)
            _isBusy.value = false
            result.onSuccess { imported ->
                _statusMessage.value = "Đã nhập gói theme \"${imported.name}\" thành công!"
                _pendingNavigateThemeId.value = imported.id
            }.onFailure { err ->
                _statusMessage.value = err.message ?: "Không thể đọc gói theme đã chọn."
            }
        }
    }

    fun installThemeToPhone(theme: ThemePack, target: ApplyTarget) {
        viewModelScope.launch {
            _isBusy.value = true
            val wallpaperResult = installer.applyWallpaper(theme, target)
            if (wallpaperResult.isSuccess) {
                installer.updateWidgetTheme(theme)
                repository.markThemeInstalled(theme.id)
                _statusMessage.value = "Đã cài theme \"${theme.name}\" (${target.labelVi}) lên điện thoại!"
            } else {
                _statusMessage.value = wallpaperResult.exceptionOrNull()?.message
                    ?: "Không thể cài hình nền lên hệ thống."
            }
            _isBusy.value = false
        }
    }

    fun createCustomTheme(
        name: String,
        author: String,
        primaryHex: String,
        secondaryHex: String,
        accentHex: String,
        isDark: Boolean,
        iconShape: IconShape,
        clockStyle: ClockStyle,
        pickedImageUri: Uri?,
        installImmediately: Boolean
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.createCustomTheme(
                name = name,
                author = author,
                primaryHex = primaryHex,
                secondaryHex = secondaryHex,
                accentHex = accentHex,
                isDark = isDark,
                iconShape = iconShape,
                clockStyle = clockStyle,
                pickedImageUri = pickedImageUri
            )
            result.onSuccess { created ->
                if (installImmediately) {
                    val applyRes = installer.applyWallpaper(created, ApplyTarget.HOME_AND_LOCK)
                    if (applyRes.isSuccess) {
                        installer.updateWidgetTheme(created)
                        repository.markThemeInstalled(created.id)
                        _statusMessage.value = "Đã tạo và cài \"${created.name}\" lên điện thoại!"
                    } else {
                        _statusMessage.value = "Đã lưu \"${created.name}\" vào thư viện."
                    }
                } else {
                    _statusMessage.value = "Đã lưu theme mới \"${created.name}\"!"
                }
                _pendingNavigateThemeId.value = created.id
            }.onFailure { err ->
                _statusMessage.value = err.message ?: "Không thể tạo gói theme."
            }
            _isBusy.value = false
        }
    }

    fun exportThemeToUri(theme: ThemePack, destinationUri: Uri) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.exportThemeToUri(theme, destinationUri)
            _isBusy.value = false
            _statusMessage.value = if (res.isSuccess) {
                "Đã xuất gói \"${theme.name}.theme\" ra bộ nhớ máy!"
            } else {
                res.exceptionOrNull()?.message ?: "Xuất gói theme thất bại."
            }
        }
    }

    fun buildShareThemeIntent(theme: ThemePack, onReady: (Intent) -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.exportThemeToCacheFile(theme)
            _isBusy.value = false
            res.onSuccess { file ->
                val app = getApplication<Application>()
                val uri = FileProvider.getUriForFile(app, "${app.packageName}.fileprovider", file)
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "application/zip"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_SUBJECT, "Gói theme ${theme.name}")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                onReady(Intent.createChooser(shareIntent, "Chia sẻ gói theme"))
            }.onFailure { err ->
                _statusMessage.value = err.message ?: "Không thể đóng gói để chia sẻ."
            }
        }
    }

    fun pinClockWidget() {
        val ok = installer.requestPinClockWidget()
        _statusMessage.value = if (ok) {
            "Đã gửi yêu cầu ghim Widget đồng hồ ra Màn hình chính."
        } else {
            "Launcher hiện tại không hỗ trợ ghim nhanh. Bạn có thể giữ màn hình chính để thêm Widget ThemeBox."
        }
    }

    fun pinAppShortcut(app: LauncherAppInfo, theme: ThemePack, customIconFile: File? = null) {
        val ok = installer.pinThemedAppShortcut(app, theme, customIconFile)
        _statusMessage.value = if (ok) {
            "Đã tạo biểu tượng \"${app.label}\" theo theme ${theme.name}!"
        } else {
            "Launcher không hỗ trợ ghim biểu tượng lối tắt trực tiếp."
        }
    }

    fun shareMtzForThemes(theme: ThemePack) {
        _statusMessage.value = if (installer.shareMtzForThemes(theme)) {
            "Đã mở chia sẻ file MTZ. Nếu Themes không xuất hiện, lưu file rồi nhập thủ công trong ứng dụng Chủ đề."
        } else {
            "Không tìm thấy file MTZ gốc. Hãy nhập lại gói .mtz."
        }
    }

    fun openSystemStyle() {
        if (!installer.openSystemWallpaperAndStyle()) {
            _statusMessage.value = "Không thể mở Cài đặt giao diện trên thiết bị này."
        }
    }

    fun deleteTheme(theme: ThemePack) {
        viewModelScope.launch {
            repository.deleteTheme(theme)
            _statusMessage.value = "Đã xóa gói theme \"${theme.name}\"."
        }
    }

    fun consumePendingNavigation() {
        _pendingNavigateThemeId.value = null
    }

    fun clearMessage() {
        _statusMessage.value = null
    }
}
