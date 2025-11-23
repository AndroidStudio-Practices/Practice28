package com.example.practice28

import android.os.Bundle
import android.os.Environment
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            FileManagerApp()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FileManagerApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var fileContents by remember { mutableStateOf<List<FileInfo>>(emptyList()) }
    var message by remember { mutableStateOf("") }

    // Загружаем содержимое файлов при запуске
    LaunchedEffect(Unit) {
        loadFileContents(context, fileContents) { contents ->
            fileContents = contents
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("File Manager") })
        },
        floatingActionButton = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        scope.launch {
                            executeFileOperations(context) { msg ->
                                message = msg
                            }
                            loadFileContents(context, fileContents) { contents ->
                                fileContents = contents
                            }
                        }
                    }
                ) {
                    Text("Создать файлы")
                }

                Button(
                    onClick = {
                        scope.launch {
                            clearJsonFiles(context) { msg ->
                                message = msg
                            }
                            loadFileContents(context, fileContents) { contents ->
                                fileContents = contents
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Очистить JSON")
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .padding(16.dp)
                .fillMaxSize()
        ) {
            if (message.isNotEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Text(
                        text = message,
                        modifier = Modifier.padding(8.dp)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
            }

            Text(
                "Содержимое файлов:",
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            if (fileContents.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Файлы не найдены")
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(fileContents) { fileInfo ->
                        FileInfoCard(fileInfo)
                    }
                }
            }
        }
    }
}

@Composable
fun FileInfoCard(fileInfo: FileInfo) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = fileInfo.fileName,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = fileInfo.filePath,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = fileInfo.content,
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

data class FileInfo(
    val fileName: String,
    val filePath: String,
    val content: String
)

// Функция для выполнения всех операций с файлами
private suspend fun executeFileOperations(
    context: android.content.Context,
    onMessage: (String) -> Unit
) = withContext(Dispatchers.IO) {
    try {
        // 1. Создать текстовый файл во внутреннем хранилище
        createInternalFile(context)

        // 2. Создать текстовый файл во внешнем хранилище
        createExternalFile(context)

        // 3. Создать папки и файлы с помощью цикла
        createFolderStructure(context)

        onMessage("Файлы успешно созданы!")
    } catch (e: Exception) {
        onMessage("Ошибка: ${e.message}")
    }
}

// 1. Создание файла во внутреннем хранилище
private fun createInternalFile(context: android.content.Context) {
    val fileName = "internal_file.txt"
    val content = "Это файл во внутреннем хранилище\nСоздан: ${java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(java.util.Date())}"

    context.openFileOutput(fileName, android.content.Context.MODE_PRIVATE).use { output ->
        output.write(content.toByteArray())
    }
}

// 2. Создание файла во внешнем хранилище
private fun createExternalFile(context: android.content.Context) {
    if (Environment.getExternalStorageState() == Environment.MEDIA_MOUNTED) {
        val fileName = "external_file.txt"
        val content = "Это файл во внешнем хранилище\nСоздан: ${java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(java.util.Date())}"

        val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        val file = File(downloadsDir, fileName)

        file.parentFile?.mkdirs()
        file.writeText(content)
    }
}

// 3. Создание структуры папок и файлов
private fun createFolderStructure(context: android.content.Context) {
    val baseDir = File(context.filesDir, "structured_data")

    // Создаем несколько папок с помощью цикла
    for (i in 1..3) {
        val folder = File(baseDir, "folder_$i")
        folder.mkdirs()

        // В каждой папке создаем подпапки и файлы
        for (j in 1..2) {
            val subFolder = File(folder, "subfolder_$j")
            subFolder.mkdirs()

            // Создаем несколько файлов в подпапках
            for (k in 1..2) {
                val fileName = when (k % 3) {
                    0 -> "data_${i}_${j}_${k}.txt"
                    1 -> "config_${i}_${j}_${k}.json"
                    else -> "info_${i}_${j}_${k}.txt"
                }

                val file = File(subFolder, fileName)
                val content = when {
                    fileName.endsWith(".json") -> """
                    {
                        "id": $k,
                        "folder": "folder_$i",
                        "subfolder": "subfolder_$j",
                        "timestamp": "${System.currentTimeMillis()}",
                        "data": "Sample data for JSON file"
                    }
                    """.trimIndent()
                    else -> "Текстовый файл: $fileName\nПапка: folder_$i/subfolder_$j\nСоздан: ${java.util.Date()}"
                }

                file.writeText(content)
            }
        }

        // Создаем также пустые папки
        val emptyFolder = File(folder, "empty_subfolder")
        emptyFolder.mkdirs()
    }
}

// 4. Рекурсивная функция для чтения содержимого файлов
private suspend fun loadFileContents(
    context: android.content.Context,
    currentContents: List<FileInfo>,
    onLoaded: (List<FileInfo>) -> Unit
) = withContext(Dispatchers.IO) {
    val fileList = mutableListOf<FileInfo>()
    val baseDir = File(context.filesDir, "structured_data")

    if (baseDir.exists()) {
        readFilesRecursively(baseDir, fileList)
    }

    withContext(Dispatchers.Main) {
        onLoaded(fileList)
    }
}

// Рекурсивная функция для обхода файлов
private fun readFilesRecursively(directory: File, fileList: MutableList<FileInfo>) {
    val files = directory.listFiles() ?: return

    for (file in files) {
        if (file.isDirectory) {
            // Рекурсивный вызов для подпапок
            readFilesRecursively(file, fileList)
        } else if (file.isFile && file.canRead()) {
            try {
                val content = file.readText()
                val relativePath = file.absolutePath.removePrefix(file.parentFile?.parentFile?.parentFile?.absolutePath ?: "")
                fileList.add(FileInfo(file.name, relativePath, content))
            } catch (e: Exception) {
                // Пропускаем файлы, которые не удалось прочитать
            }
        }
    }
}

// 6. Очистка JSON файлов
private suspend fun clearJsonFiles(
    context: android.content.Context,
    onMessage: (String) -> Unit
) = withContext(Dispatchers.IO) {
    try {
        val baseDir = File(context.filesDir, "structured_data")
        var deletedCount = 0

        if (baseDir.exists()) {
            deletedCount = deleteJsonFilesRecursively(baseDir)
        }

        withContext(Dispatchers.Main) {
            onMessage("Удалено JSON файлов: $deletedCount")
        }
    } catch (e: Exception) {
        withContext(Dispatchers.Main) {
            onMessage("Ошибка при удалении: ${e.message}")
        }
    }
}

// Рекурсивное удаление JSON файлов
private fun deleteJsonFilesRecursively(directory: File): Int {
    var count = 0
    val files = directory.listFiles() ?: return count

    for (file in files) {
        if (file.isDirectory) {
            count += deleteJsonFilesRecursively(file)
        } else if (file.isFile && file.name.endsWith(".json")) {
            if (file.delete()) {
                count++
            }
        }
    }

    return count
}