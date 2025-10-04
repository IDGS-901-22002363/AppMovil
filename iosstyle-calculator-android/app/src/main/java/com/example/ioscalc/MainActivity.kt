\
package com.example.ioscalc

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    CalculatorScreen()
                }
            }
        }
    }
}

private enum class Op { ADD, SUB, MUL, DIV, NONE }

private data class CalcState(
    val display: String = "0",
    val accumulator: Double? = null,
    val pending: Op = Op.NONE,
    val overwrite: Boolean = true,  // overwrite display on next digit
    val justEvaluated: Boolean = false
)

@Composable
fun CalculatorScreen() {
    var state by remember { mutableStateOf(CalcState()) }

    fun setDisplayFromDouble(v: Double) {
        // Trim trailing .0 like iOS
        val s = if (v % 1.0 == 0.0) v.toLong().toString() else v.toString()
        state = state.copy(display = s.take(15))
    }

    fun onDigit(d: String) {
        val current = if (state.overwrite || state.display == "0") "" else state.display
        val next = (current + d).take(15)
        state = state.copy(display = next.ifEmpty { "0" }, overwrite = false, justEvaluated = false)
    }

    fun onDot() {
        if (state.overwrite) {
            state = state.copy(display = "0.", overwrite = false, justEvaluated = false)
        } else if (!state.display.contains(".")) {
            state = state.copy(display = state.display + ".", justEvaluated = false)
        }
    }

    fun applyPending(op: Op, nextValue: Double) {
        val acc = state.accumulator
        if (acc == null) {
            state = state.copy(accumulator = nextValue, pending = op, overwrite = true, justEvaluated = false)
            return
        }
        val result = when (state.pending) {
            Op.ADD -> acc + nextValue
            Op.SUB -> acc - nextValue
            Op.MUL -> acc * nextValue
            Op.DIV -> if (nextValue == 0.0) Double.NaN else acc / nextValue
            Op.NONE -> nextValue
        }
        state = state.copy(accumulator = result, pending = op, overwrite = true, justEvaluated = false)
        setDisplayFromDouble(result)
    }

    fun onOperator(op: Op) {
        val value = state.display.toDoubleOrNull() ?: 0.0
        applyPending(op, value)
    }

    fun onEquals() {
        val value = state.display.toDoubleOrNull() ?: 0.0
        val acc = state.accumulator
        if (acc == null && state.pending == Op.NONE) {
            // Nothing to compute
            return
        }
        val result = when (state.pending) {
            Op.ADD -> (acc ?: 0.0) + value
            Op.SUB -> (acc ?: 0.0) - value
            Op.MUL -> (acc ?: 0.0) * value
            Op.DIV -> if (value == 0.0) Double.NaN else (acc ?: 0.0) / value
            Op.NONE -> value
        }
        setDisplayFromDouble(result)
        state = state.copy(accumulator = null, pending = Op.NONE, overwrite = true, justEvaluated = true)
    }

    fun onClear() {
        state = CalcState()
    }

    fun onToggleSign() {
        val v = state.display.toDoubleOrNull() ?: return
        setDisplayFromDouble(-v)
        state = state.copy(overwrite = true)
    }

    fun onPercent() {
        // iOS behavior: percentage of current number
        val v = state.display.toDoubleOrNull() ?: return
        setDisplayFromDouble(v / 100.0)
        state = state.copy(overwrite = true)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Display
            Text(
                text = state.display,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 32.dp),
                style = TextStyle(
                    fontSize = 64.sp,
                    fontWeight = FontWeight.Light,
                    textAlign = TextAlign.End
                )
            )

            val btnSpacing = 12.dp

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(btnSpacing)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(btnSpacing)
                ) {
                    FuncButton(text = if (state.display != "0" || state.accumulator != null) "C" else "AC",
                        onClick = { onClear() })
                    FuncButton("±", onClick = { onToggleSign() })
                    FuncButton("%", onClick = { onPercent() })
                    OpButton("÷", onClick = { onOperator(Op.DIV) }, selected = state.pending == Op.DIV)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(btnSpacing)) {
                    NumButton("7", onClick = { onDigit("7") })
                    NumButton("8", onClick = { onDigit("8") })
                    NumButton("9", onClick = { onDigit("9") })
                    OpButton("×", onClick = { onOperator(Op.MUL) }, selected = state.pending == Op.MUL)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(btnSpacing)) {
                    NumButton("4", onClick = { onDigit("4") })
                    NumButton("5", onClick = { onDigit("5") })
                    NumButton("6", onClick = { onDigit("6") })
                    OpButton("−", onClick = { onOperator(Op.SUB) }, selected = state.pending == Op.SUB)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(btnSpacing)) {
                    NumButton("1", onClick = { onDigit("1") })
                    NumButton("2", onClick = { onDigit("2") })
                    NumButton("3", onClick = { onDigit("3") })
                    OpButton("+", onClick = { onOperator(Op.ADD) }, selected = state.pending == Op.ADD)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(btnSpacing)) {
                    ZeroButton(onClick = { onDigit("0") })
                    NumButton(".", onClick = { onDot() })
                    OpButton("=", onClick = { onEquals() }, selected = false)
                }
            }
        }
    }
}

@Composable
private fun BaseButton(
    text: String,
    background: androidx.compose.ui.graphics.Color,
    contentColor: androidx.compose.ui.graphics.Color = androidx.compose.ui.graphics.Color.White,
    weight: Float = 1f,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        modifier = Modifier
            .weight(weight)
            .height(72.dp)
            .clip(RoundedCornerShape(36.dp)),
        colors = ButtonDefaults.buttonColors(
            containerColor = background,
            contentColor = contentColor
        ),
        contentPadding = PaddingValues(0.dp)
    ) {
        Text(text = text, fontSize = 28.sp, textAlign = TextAlign.Center)
    }
}

@Composable
private fun NumButton(text: String, onClick: () -> Unit) {
    val bg = androidx.compose.ui.graphics.Color(0xFF505050) // dark gray
    BaseButton(text, bg, onClick = onClick)
}

@Composable
private fun ZeroButton(onClick: () -> Unit) {
    val bg = androidx.compose.ui.graphics.Color(0xFF505050)
    Button(
        onClick = onClick,
        modifier = Modifier
            .weight(2f)
            .height(72.dp)
            .clip(RoundedCornerShape(36.dp)),
        colors = ButtonDefaults.buttonColors(containerColor = bg, contentColor = androidx.compose.ui.graphics.Color.White),
        contentPadding = PaddingValues(horizontal = 24.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Start, modifier = Modifier.fillMaxWidth()) {
            Text(text = "0", fontSize = 28.sp)
        }
    }
}

@Composable
private fun FuncButton(text: String, onClick: () -> Unit) {
    val bg = androidx.compose.ui.graphics.Color(0xFFA5A5A5) // light gray
    BaseButton(text, bg, contentColor = androidx.compose.ui.graphics.Color.Black, onClick = onClick)
}

@Composable
private fun OpButton(text: String, selected: Boolean, onClick: () -> Unit) {
    val orange = androidx.compose.ui.graphics.Color(0xFFFF9F0A)
    val white = androidx.compose.ui.graphics.Color.White
    val bg = if (selected) white else orange
    val fg = if (selected) orange else white
    BaseButton(text, background = bg, contentColor = fg, onClick = onClick)
}
