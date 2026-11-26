import java.io.File

fun main(arguments: Array<String>) {
    val featureNameInput = arguments.getOrNull(0).orEmpty()
    val featureType = arguments.getOrNull(1)
        ?.lowercase()
        .orEmpty()
        .ifBlank { "local" }

    val dryRun = arguments.getOrNull(2)
        ?.toBooleanStrictOrNull()
        ?: false

    val projectRoot = arguments.getOrNull(3)
        ?.let(::File)
        ?: error("Project root was not supplied.")

    require(featureNameInput.matches(Regex("[A-Za-z][A-Za-z0-9]*"))) {
        "Use -PfeatureName with a name containing only letters or numbers."
    }

    require(
        featureType in setOf(
            "local",
            "graphql",
            "hybrid",
            "ui"
        )
    ) {
        "featureType must be local, graphql, hybrid, or ui."
    }

    val className = featureNameInput
        .replaceFirstChar { character ->
            character.uppercase()
        }

    val packageName = featureNameInput
        .replaceFirstChar { character ->
            character.lowercase()
        }

    val sourceRoot = projectRoot.resolve(
        "app/src/main/java/com/julesmeister/tipid"
    )

    val generatedFiles = mutableListOf<GeneratedFile>()

    if (featureType != "ui") {
        generatedFiles += GeneratedFile(
            sourceRoot.resolve("domain/model/$className.kt"),
            domainModel(className)
        )

        generatedFiles += GeneratedFile(
            sourceRoot.resolve(
                "domain/repository/${className}Repository.kt"
            ),
            repositoryContract(className)
        )
    }

    if (featureType == "local" || featureType == "hybrid") {
        generatedFiles += GeneratedFile(
            sourceRoot.resolve(
                "data/local/entity/${className}Entity.kt"
            ),
            entity(className, packageName)
        )

        generatedFiles += GeneratedFile(
            sourceRoot.resolve(
                "data/local/dao/${className}Dao.kt"
            ),
            dao(className, packageName)
        )

        generatedFiles += GeneratedFile(
            sourceRoot.resolve(
                "data/mapper/${className}Mapper.kt"
            ),
            mapper(className)
        )

        generatedFiles += GeneratedFile(
            sourceRoot.resolve(
                "data/repository/Room${className}Repository.kt"
            ),
            roomRepository(className)
        )
    }

    generatedFiles += GeneratedFile(
        sourceRoot.resolve(
            "feature/$packageName/${className}UiState.kt"
        ),
        uiState(className, packageName)
    )

    generatedFiles += GeneratedFile(
        sourceRoot.resolve(
            "feature/$packageName/${className}ViewModel.kt"
        ),
        viewModel(className, packageName)
    )

    generatedFiles += GeneratedFile(
        sourceRoot.resolve(
            "feature/$packageName/${className}Screen.kt"
        ),
        screen(className, packageName)
    )

    println()
    println("Tipid feature: $className")
    println("Type: $featureType")
    println()

    generatedFiles.forEach { generatedFile ->
        val relativePath = generatedFile.file
            .relativeTo(projectRoot)
            .invariantSeparatorsPath

        when {
            generatedFile.file.exists() -> {
                println("SKIPPED: $relativePath")
            }

            dryRun -> {
                println("CREATE: $relativePath")
            }

            else -> {
                generatedFile.file.parentFile.mkdirs()
                generatedFile.file.writeText(generatedFile.content)
                println("CREATED: $relativePath")
            }
        }
    }

    println()

    if (dryRun) {
        println("Dry run complete. No files were changed.")
    } else {
        println("Feature generation complete.")
    }
}

private data class GeneratedFile(
    val file: File,
    val content: String
)

private fun domainModel(className: String): String = """
package com.julesmeister.tipid.domain.model

data class $className(
    val id: String,
    val name: String
)
""".trimIndent() + "\n"

private fun repositoryContract(className: String): String = """
package com.julesmeister.tipid.domain.repository

import com.julesmeister.tipid.domain.model.$className
import kotlinx.coroutines.flow.Flow

interface ${className}Repository {

    fun observeAll(): Flow<List<$className>>

    suspend fun getById(id: String): $className?

    suspend fun save(item: $className)

    suspend fun deleteById(id: String)
}
""".trimIndent() + "\n"

private fun entity(
    className: String,
    packageName: String
): String = """
package com.julesmeister.tipid.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "${packageName}_items")
data class ${className}Entity(
    @PrimaryKey
    val id: String,
    val name: String,
    val createdAtEpochMillis: Long,
    val updatedAtEpochMillis: Long
)
""".trimIndent() + "\n"

private fun dao(
    className: String,
    packageName: String
): String = """
package com.julesmeister.tipid.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.julesmeister.tipid.data.local.entity.${className}Entity
import kotlinx.coroutines.flow.Flow

@Dao
interface ${className}Dao {

    @Query(
        "SELECT * FROM ${packageName}_items " +
            "ORDER BY name COLLATE NOCASE ASC"
    )
    fun observeAll(): Flow<List<${className}Entity>>

    @Query(
        "SELECT * FROM ${packageName}_items " +
            "WHERE id = :id LIMIT 1"
    )
    suspend fun getById(id: String): ${className}Entity?

    @Upsert
    suspend fun upsert(item: ${className}Entity)

    @Query(
        "DELETE FROM ${packageName}_items WHERE id = :id"
    )
    suspend fun deleteById(id: String)
}
""".trimIndent() + "\n"

private fun mapper(className: String): String = """
package com.julesmeister.tipid.data.mapper

import com.julesmeister.tipid.data.local.entity.${className}Entity
import com.julesmeister.tipid.domain.model.$className

fun ${className}Entity.toDomain(): $className {
    return $className(
        id = id,
        name = name
    )
}

fun $className.toEntity(
    currentTimeMillis: Long = System.currentTimeMillis()
): ${className}Entity {
    return ${className}Entity(
        id = id,
        name = name,
        createdAtEpochMillis = currentTimeMillis,
        updatedAtEpochMillis = currentTimeMillis
    )
}
""".trimIndent() + "\n"

private fun roomRepository(className: String): String = """
package com.julesmeister.tipid.data.repository

import com.julesmeister.tipid.data.local.dao.${className}Dao
import com.julesmeister.tipid.data.mapper.toDomain
import com.julesmeister.tipid.data.mapper.toEntity
import com.julesmeister.tipid.domain.model.$className
import com.julesmeister.tipid.domain.repository.${className}Repository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Singleton
class Room${className}Repository @Inject constructor(
    private val dao: ${className}Dao
) : ${className}Repository {

    override fun observeAll(): Flow<List<$className>> {
        return dao.observeAll().map { entities ->
            entities.map { entity ->
                entity.toDomain()
            }
        }
    }

    override suspend fun getById(id: String): $className? {
        return dao.getById(id)?.toDomain()
    }

    override suspend fun save(item: $className) {
        dao.upsert(item.toEntity())
    }

    override suspend fun deleteById(id: String) {
        dao.deleteById(id)
    }
}
""".trimIndent() + "\n"

private fun uiState(
    className: String,
    packageName: String
): String = """
package com.julesmeister.tipid.feature.$packageName

import com.julesmeister.tipid.domain.model.$className

data class ${className}UiState(
    val isLoading: Boolean = true,
    val items: List<$className> = emptyList(),
    val errorMessage: String? = null
)
""".trimIndent() + "\n"

private fun viewModel(
    className: String,
    packageName: String
): String = """
package com.julesmeister.tipid.feature.$packageName

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.julesmeister.tipid.domain.repository.${className}Repository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

@HiltViewModel
class ${className}ViewModel @Inject constructor(
    repository: ${className}Repository
) : ViewModel() {

    val uiState = repository
        .observeAll()
        .map { items ->
            ${className}UiState(
                isLoading = false,
                items = items
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = ${className}UiState()
        )
}
""".trimIndent() + "\n"

private fun screen(
    className: String,
    packageName: String
): String = """
package com.julesmeister.tipid.feature.$packageName

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun ${className}Screen(
    uiState: ${className}UiState,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "$className",
            style = MaterialTheme.typography.headlineMedium
        )

        when {
            uiState.isLoading -> {
                Text(text = "Loading...")
            }

            uiState.errorMessage != null -> {
                Text(text = uiState.errorMessage)
            }

            uiState.items.isEmpty() -> {
                Text(text = "No items yet.")
            }

            else -> {
                uiState.items.forEach { item ->
                    Text(text = item.name)
                }
            }
        }
    }
}
""".trimIndent() + "\n"