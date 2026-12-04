package com.barberpro.app.ui.util

import android.content.Context
import com.barberpro.app.BarberProApp
import com.barberpro.app.data.AppContainer

fun Context.container(): AppContainer = (applicationContext as BarberProApp).container