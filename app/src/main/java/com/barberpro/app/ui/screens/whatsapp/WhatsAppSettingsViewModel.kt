package com.barberpro.app.ui.screens.whatsapp

import android.content.Context
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.barberpro.app.util.WhatsAppTemplates
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class WhatsAppSettingsViewModel : ViewModel() {

    private val _templates = MutableStateFlow<WhatsAppTemplates.Templates?>(null)
    val templates: StateFlow<WhatsAppTemplates.Templates?> = _templates

    val message = mutableStateOf<String?>(null)

    /** Variable pendiente de insertar (la pantalla la consume). */
    val pendingVariable = mutableStateOf<String?>(null)

    /** Contexto de aplicación fijado desde la pantalla en LaunchedEffect. */
    private var appContext: Context? = null

    fun attach(context: Context) {
        if (appContext != null) return
        appContext = context.applicationContext
        viewModelScope.launch {
            WhatsAppTemplates.templates(context.applicationContext).collect { _templates.value = it }
        }
    }

    fun saveConfirmation(context: Context, text: String) {
        viewModelScope.launch {
            WhatsAppTemplates.saveConfirmation(context.applicationContext, text)
            message.value = "Plantilla de confirmación guardada"
        }
    }

    fun saveReminder(context: Context, text: String) {
        viewModelScope.launch {
            WhatsAppTemplates.saveReminder(context.applicationContext, text)
            message.value = "Plantilla de recordatorio guardada"
        }
    }

    fun restoreDefaults(context: Context) {
        viewModelScope.launch {
            WhatsAppTemplates.restoreDefaults(context.applicationContext)
            message.value = "Plantillas restauradas"
        }
    }

    fun insertVariable(v: String) {
        pendingVariable.value = v
    }
}
