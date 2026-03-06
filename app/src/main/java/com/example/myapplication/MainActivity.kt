package com.example.myapplication

import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.ui.theme.MyApplicationTheme
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity(), SensorEventListener {
    lateinit var sm: SensorManager
    var rx by mutableStateOf(0f)
    var ry by mutableStateOf(0f)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        sm = getSystemService(SENSOR_SERVICE) as SensorManager
        setContent {
            MyApplicationTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    Greeting(
                        name = "Android",
                        modifier = Modifier.padding(innerPadding)
                        ,rx,ry
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        sm.registerListener(this,sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER),1)
    }

    override fun onPause() {
        super.onPause()
        sm.unregisterListener(this)
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    override fun onSensorChanged(event: SensorEvent?) {
        event?.let {
            rx = -it.values[0]
            ry = it.values[1]
        }
    }
}

data class QSS(val text: String,val ans: Int)

@Composable
fun Greeting(name: String, modifier: Modifier = Modifier, rx: Float, ry: Float) {
    val configuration = LocalConfiguration.current
    val density  = LocalDensity.current
    val w = with(density){configuration.screenWidthDp.dp.toPx()}
    val h = with(density){configuration.screenHeightDp.dp.toPx()}
    val dot = with(density){25.dp.toPx()}
    val dott = with(density){30.dp.toPx()}
    val qs = listOf(
        QSS("1+1=",2),
        QSS("4-3=",2),
        QSS("2*2=",2),
        QSS("6/2=",2),
    )
    val speed = 2f
    var cp by remember { mutableStateOf(Offset(w/2,h/2)) }
    var cal by remember { mutableStateOf(Offset.Zero) }
    var sc by remember { mutableStateOf(0) }
    var lock by remember { mutableStateOf(false) }
    var locked by remember { mutableStateOf(0L) }
    var pt by remember { mutableStateOf(0f) }
    var qIdx by remember { mutableStateOf(0) }
    val q = qs.getOrElse(qIdx){qs.last()}
    val r1 = Rect(w * 0.1f,h*0.2f,w*0.45f,h*0.3f)
    val r2 = Rect(w * 0.55f,h*0.2f,w*0.9f,h*0.3f)
    val r3 = Rect(w * 0.1f,h*0.7f,w*0.45f,h*0.8f)
    val r4 = Rect(w * 0.55f,h*0.7f,w*0.9f,h*0.8f)
    val cR = Rect(cp,dot)
    var hover = 0
    if (!lock){
        if (cR.overlaps(r1)) hover = 1 else
            if (cR.overlaps(r2)) hover = 2 else
                if (cR.overlaps(r3)) hover = 3 else
                    if (cR.overlaps(r4)) hover = 4
        if (hover > 0){
            pt+= 0.01f
            if (pt>= 1){
                val ct = hover == q.ans
                if (ct) sc += 10
                else{
                    lock = true
                    locked = System.currentTimeMillis() + 2000
                }
                qIdx = (qIdx + 1) % qs.size
                cp = Offset(w/2,h/2)
                pt = 0f
            }
        }else pt = 0f
    }
    LaunchedEffect(rx,ry,pt) {
        while (true){
            if (lock && System.currentTimeMillis() > locked) lock = false
            if (!lock){
                cp = Offset((cp.x + (rx - cal.x)*speed).coerceIn(0f,w + dott),(cp.y + (ry - cal.y)*speed).coerceIn(0f,h + dott))
            }
            delay(16)
        }
    }
    Box(Modifier.fillMaxSize().background(Color.White)){
        Box(Modifier.fillMaxSize().statusBarsPadding()){
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("分數：$sc", fontSize = 36.sp, color = Color.Black)
                Text("題目", fontSize = 24.sp, color = Color.Black)
                Text(qs[qIdx].text, fontSize = 48.sp, color = Color.Black)
            }
            DQ("1",r1,hover==1)
            DQ("2",r2,hover==2)
            DQ("3",r3,hover==3)
            DQ("4",r4,hover==4)
        }
        Button(onClick = {cp = Offset(w/2,h/2);cal = Offset(rx,ry)},Modifier.align(Alignment.Center)) { Text("校正") }
        Box(Modifier.size(30.dp).offset{ IntOffset(cp.x.toInt(),cp.y.toInt()) }, Alignment.Center){
            if (pt > 0f){
                CircularProgressIndicator(
                    progress = {pt},Modifier.fillMaxSize(),
                    Color.Red,
                    strokeWidth = 3.dp
                )
            }
            Box(Modifier.size(20.dp).clip(CircleShape).background(Color.Red))
        }
        if (lock){
            Box(Modifier.fillMaxSize().background(Color.Black.copy(0.7f))){Text("LOCK", fontSize = 72.sp,color = Color.Red)}
        }
    }
}

@Composable
fun DQ(x0: String, x1: Rect, x2: Boolean) {
    val density = LocalDensity.current
    Box(Modifier.offset(with(density){x1.left.toDp()},with(density){x1.top.toDp()})
        .size(with(density){x1.width.toDp()},with(density){x1.height.toDp()})
        .background(if (x2) Color.Blue else Color.Green),Alignment.Center
    ){Text(x0, fontSize = 60.sp,color=Color.Black)}
}