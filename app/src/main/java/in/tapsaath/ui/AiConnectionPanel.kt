package `in`.tapsaath.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.*
import `in`.tapsaath.R
import `in`.tapsaath.ai.*

@Composable
fun AiConnectionPanel() {
    val context=LocalContext.current.applicationContext
    val store=remember(context) { AiConnectionStore(context) }
    val current=remember { store.load() }
    var endpoint by remember { mutableStateOf(current.endpoint) }
    var token by remember { mutableStateOf(current.token) }
    var verified by remember { mutableStateOf(current.freeTierVerified) }
    var message by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    val scope=rememberCoroutineScope()
    Text(stringResource(R.string.ai_connection),style=MaterialTheme.typography.titleMedium)
    Text(stringResource(R.string.ai_connection_help),style=MaterialTheme.typography.bodySmall)
    OutlinedTextField(endpoint,{endpoint=it},label={Text(stringResource(R.string.ai_endpoint))},singleLine=true,modifier=Modifier.fillMaxWidth())
    OutlinedTextField(token,{token=it},label={Text(stringResource(R.string.ai_token))},singleLine=true,visualTransformation=PasswordVisualTransformation(),modifier=Modifier.fillMaxWidth())
    Row { Checkbox(verified,{verified=it}); Text(stringResource(R.string.ai_verified),Modifier.padding(top=12.dp),style=MaterialTheme.typography.bodySmall) }
    val connection=AiConnection(endpoint.trim(),token.trim(),verified)
    Button(enabled=connection.valid&&!busy,onClick={
        busy=true
        scope.launch {
            message=try { val model=withContext(Dispatchers.IO) { store.save(connection);GuidanceApiClient(connection).check() };"✓ $model" }
            catch(_:Exception){"Connection check failed. Check endpoint, access token and backend setup."}
            busy=false
        }
    }) { Text(stringResource(if(busy) R.string.ai_checking else R.string.ai_save_check)) }
    if(message.isNotBlank()) Text(message,style=MaterialTheme.typography.bodySmall)
}
