package com.easycd.nyamnyam.core.ui.component

/**
 * 줄을 바꿀 때 '성수 파/스타'처럼 낱말 가운데서 끊지 않도록, 낱말 안 글자 사이에 보이지 않는
 * 이음표(U+2060)를 넣는다. 띄어쓰기에서만 줄이 바뀐다. 한 낱말이 한 줄보다 길면 그때는 어쩔 수 없이 끊긴다.
 * 화면에 보이는 글자에만 쓴다(화면 읽기 설명이나 저장 값에는 쓰지 않는다).
 */
fun keepWords(text: String): String =
    text.split(' ').joinToString(" ") { word -> word.toList().joinToString(WORD_JOINER) }

private const val WORD_JOINER = "⁠"
