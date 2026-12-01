package com.example.miagenda.util

import android.os.Bundle
import android.util.Log
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.OnApplyWindowInsetsListener
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

// Clase base que heredan las 4 actividades.
// Registra logs del ciclo de vida (RC9) y aplica margenes del sistema.
abstract class ActividadConLogs : AppCompatActivity() {

    // Escribe un log con el nombre de la Activity y el evento
    private fun registrar(evento: String) {
        Log.d(javaClass.simpleName, evento)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        registrar("onCreate - estado guardado = " + (savedInstanceState != null))
    }

    override fun onStart() {
        super.onStart()
        registrar("onStart")
    }

    override fun onResume() {
        super.onResume()
        registrar("onResume")
    }

    override fun onPause() {
        registrar("onPause")
        super.onPause()
    }

    override fun onStop() {
        registrar("onStop")
        super.onStop()
    }

    override fun onDestroy() {
        registrar("onDestroy - rotacion = $isChangingConfigurations")
        super.onDestroy()
    }

    // Aplica los margenes del sistema (barra de estado, teclado, etc.)
    protected fun aplicarMargenesSistema(root: View) {
        val paddingIzq = root.paddingLeft
        val paddingArr = root.paddingTop
        val paddingDer = root.paddingRight
        val paddingAbj = root.paddingBottom

        ViewCompat.setOnApplyWindowInsetsListener(root, object : OnApplyWindowInsetsListener {
            override fun onApplyWindowInsets(view: View, insets: WindowInsetsCompat): WindowInsetsCompat {
                val barras = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.ime()
                )
                view.setPadding(
                    paddingIzq + barras.left,
                    paddingArr + barras.top,
                    paddingDer + barras.right,
                    paddingAbj + barras.bottom
                )
                return insets
            }
        })
        ViewCompat.requestApplyInsets(root)
    }
}
