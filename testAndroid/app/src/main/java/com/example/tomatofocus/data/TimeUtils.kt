package com.example.tomatofocus.data

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** 时间格式化小工具 */
private val dayFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
private val hhmmFmt = SimpleDateFormat("HH:mm", Locale.getDefault())
private val mmddFmt = SimpleDateFormat("MM-dd", Locale.getDefault())
private val mmddhhmmFmt = SimpleDateFormat("MM-dd HH:mm", Locale.getDefault())

fun dayKeyOf(ts: Long): String = dayFmt.format(Date(ts))

fun todayKey(): String = dayKeyOf(System.currentTimeMillis())

fun hhmm(ts: Long): String = hhmmFmt.format(Date(ts))

fun mmdd(ts: Long): String = mmddFmt.format(Date(ts))

fun mmddhhmm(ts: Long): String = mmddhhmmFmt.format(Date(ts))
