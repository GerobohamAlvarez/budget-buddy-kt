package com.budgetbuddy.frontend

import kotlin.test.Test
import kotlin.test.assertEquals

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

import com.budgetbuddy.frontend.theme.BudgetBuddyTheme
import com.budgetbuddy.frontend.theme.ThemeMode
import com.budgetbuddy.frontend.ui.AreaChart
import com.budgetbuddy.frontend.ui.BarChart
import com.budgetbuddy.frontend.ui.BarGroup
import com.budgetbuddy.frontend.ui.ChartTip
import com.budgetbuddy.frontend.ui.NextToPointer
import com.budgetbuddy.frontend.ui.TipLine
import com.budgetbuddy.frontend.ui.sliceAt

@OptIn(ExperimentalTestApi::class)
class ChartTipTest {
    private val tip: @Composable (
        Int,
    ) -> ChartTip = { index -> ChartTip("part $index", listOf(TipLine("worth", "$index €"))) }

    private fun ComposeUiTest.point(
        x: Float,
        part: Int?,
    ) {
        onNodeWithTag("chart").performMouseInput { moveTo(Offset(width * x, height / 2f)) }
        waitForIdle()
        if (part ==
            null
        ) {
            onNodeWithTag("chart-tip").assertDoesNotExist()
        } else {
            onNodeWithText("part $part").assertExists()
        }
    }

    @Test
    fun `the pointer says what each month is, and the end of the forecast`() =
        runComposeUiTest {
            setContent {
                BudgetBuddyTheme(ThemeMode.LIGHT) {
                    Box(Modifier.testTag("chart").size(400.dp, 200.dp)) {
                        AreaChart(
                            listOf(1, 2, 3),
                            Color.Green,
                            "money",
                            Modifier.size(400.dp, 200.dp),
                            9L to 6,
                            tipOf = tip,
                        )
                    }
                }
            }
            onNodeWithTag("chart-tip").assertDoesNotExist()
            point(0.01f, 0)
            point(0.13f, 1)
            point(0.3f, 2)
            point(0.95f, 3)
            onNodeWithTag("chart").performMouseInput { exit() }
            onNodeWithTag("chart-tip").assertDoesNotExist()
        }

    @Test
    fun `a finger leaves what it touched in sight`() =
        runComposeUiTest {
            setContent {
                BudgetBuddyTheme(ThemeMode.DARK) {
                    Box(Modifier.testTag("chart").size(400.dp, 200.dp)) {
                        BarChart(List(4) { BarGroup("m$it", 5, 3) }, Color.Green, Color.White, "bars", tipOf = tip)
                    }
                }
            }
            onNodeWithTag("chart").performTouchInput {
                down(Offset(width * 0.6f, 40f))
                up()
            }
            onNodeWithText("part 2").assertExists()
        }

    @Test
    fun `finds the slice of a ring`() {
        val size = IntSize(200, 200)
        val values = listOf(50L, 25L, 25L)
        assertEquals(0, sliceAt(Offset(190f, 100f), size, values))
        assertEquals(1, sliceAt(Offset(60f, 180f), size, values))
        assertEquals(2, sliceAt(Offset(60f, 20f), size, values))
        assertEquals(null, sliceAt(Offset(100f, 100f), size, values))
        assertEquals(null, sliceAt(Offset(2f, 2f), size, values))
    }

    @Test
    fun `the box stays inside the window and never under the pointer`() {
        fun place(
            x: Float,
            y: Float,
        ) = NextToPointer(Offset(x, y), 10).calculatePosition(
            IntRect(100, 50, 500, 250),
            IntSize(520, 300),
            LayoutDirection.Ltr,
            IntSize(120, 60),
        )
        assertEquals(IntOffset(210, 80), place(100f, 100f))
        assertEquals(IntOffset(360, 80), place(390f, 100f))
        assertEquals(IntOffset(210, 65), place(100f, 5f))
    }
}
