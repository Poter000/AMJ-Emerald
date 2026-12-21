/*
 * Emerald Launcher, nieoficjalna modyfikacja Zalith Launcher 2 (GPL-3.0)
 */
package com.movtery.zalithlauncher.emerald

import android.view.KeyEvent
import android.view.MotionEvent
import com.movtery.inputmap.keycodes.LwjglGlfwKeycode
import org.lwjgl.glfw.CallbackBridge

/**
 * Boczne przyciski myszy (wstecz/dalej) podłączonej przez OTG.
 *
 * Android zgłasza je dwa razy: w stanie przycisków MotionEvent (BUTTON_BACK/BUTTON_FORWARD)
 * i jako klawisze KEYCODE_BACK/KEYCODE_FORWARD. Upstream przekazywał do gry tylko lewy, prawy
 * i środkowy przycisk, a KEYCODE_BACK z myszy zamieniał na prawy klik (obejście dla systemów,
 * które tak zgłaszają prawy przycisk). Przez to bocznych przycisków nie dało się przypisać
 * w sterowaniu Minecrafta.
 *
 * Teraz gra dostaje je jako przycisk myszy 4 i 5. Klawisz z myszy jest pomijany, jeśli ten sam
 * przycisk przyszedł już w MotionEvent; przy pierwszym naciśnięciu klawisz przychodzi przed
 * MotionEvent, więc gra może dostać „wciśnięty” dwa razy, co niczego nie psuje.
 */
object EmeraldMouseButtons {
    @Volatile private var motionSecondary = false
    @Volatile private var motionBack = false
    @Volatile private var motionForward = false

    /** Wywoływane dla każdego przycisku myszy zgłoszonego w MotionEvent. */
    fun noteMotionButton(button: Int) {
        when (button) {
            MotionEvent.BUTTON_SECONDARY -> motionSecondary = true
            MotionEvent.BUTTON_BACK -> motionBack = true
            MotionEvent.BUTTON_FORWARD -> motionForward = true
        }
    }

    /**
     * Klawisz KEYCODE_BACK z myszy jest bocznym przyciskiem, jeśli prawy przycisk działa
     * już normalnie przez MotionEvent. W przeciwnym razie to stare obejście (prawy klik).
     */
    fun isSideBack(event: KeyEvent): Boolean =
        event.keyCode == KeyEvent.KEYCODE_BACK && motionSecondary

    /** Obsługuje KEYCODE_BACK/KEYCODE_FORWARD z myszy jako przyciski myszy 4/5. */
    fun handleSideKey(event: KeyEvent) {
        val pressed = event.action == KeyEvent.ACTION_DOWN
        if (event.repeatCount > 0) return
        when (event.keyCode) {
            KeyEvent.KEYCODE_BACK -> if (!motionBack) {
                CallbackBridge.sendMouseButton(LwjglGlfwKeycode.GLFW_MOUSE_BUTTON_4.toInt(), pressed)
            }
            KeyEvent.KEYCODE_FORWARD -> if (!motionForward) {
                CallbackBridge.sendMouseButton(LwjglGlfwKeycode.GLFW_MOUSE_BUTTON_5.toInt(), pressed)
            }
        }
    }
}
