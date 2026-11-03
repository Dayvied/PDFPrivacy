#!/usr/bin/env python3
"""
Kotlin feature generator: Room + Hilt + Retrofit (kotlinx.serialization) + Compose/StateFlow.

Usage:
    python gen_feature.py user.json --out app/src/main/java [--force]

No third-party dependencies. Needs Python 3.8+.
"""
import argparse
import json
import sys
from pathlib import Path

# ----------------------------------------------------------------------------
# Templates. Placeholders use {{NAME}} so Kotlin's $ and { } stay untouched.
# ----------------------------------------------------------------------------

ENTITY = """package {{PKG}}.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
{{IMPORTS}}
@Entity(tableName = "{{TABLE}}")
data class {{ENTITY}}Entity(
{{ENTITY_FIELDS}}
)
"""

DTO = """package {{PKG}}.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
{{IMPORTS}}
@Serializable
data class {{ENTITY}}Dto(
{{DTO_FIELDS}}
)
"""

DOMAIN = """package {{PKG}}.domain.model
{{IMPORTS}}
data class {{ENTITY}}(
{{DOMAIN_FIELDS}}
)
"""

DAO = """package {{PKG}}.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import {{PKG}}.data.local.entity.{{ENTITY}}Entity
import kotlinx.coroutines.flow.Flow

@Dao
abstract class {{ENTITY}}Dao {

    @Query("SELECT * FROM {{TABLE}}")
    abstract fun observeAll(): Flow<List<{{ENTITY}}Entity>>

    @Query("SELECT * FROM {{TABLE}} WHERE {{PK_NAME}} = :{{PK_NAME}}")
    abstract fun observeById({{PK_NAME}}: {{PK_TYPE}}): Flow<{{ENTITY}}Entity?>

    @Upsert
    abstract suspend fun upsert(item: {{ENTITY}}Entity)

    @Upsert
    abstract suspend fun upsertAll(items: List<{{ENTITY}}Entity>)

    @Query("DELETE FROM {{TABLE}} WHERE {{PK_NAME}} = :{{PK_NAME}}")
    abstract suspend fun deleteById({{PK_NAME}}: {{PK_TYPE}})

    @Query("DELETE FROM {{TABLE}}")
    abstract suspend fun clear()

    @Transaction
    open suspend fun replaceAll(items: List<{{ENTITY}}Entity>) {
        clear()
        upsertAll(items)
    }
}
"""

API = """package {{PKG}}.data.remote.api

import {{PKG}}.data.remote.dto.{{ENTITY}}Dto
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

interface {{ENTITY}}Api {

    @GET("{{ENDPOINT}}")
    suspend fun getAll(): List<{{ENTITY}}Dto>

    @GET("{{ENDPOINT}}/{{{PK_NAME}}}")
    suspend fun getById(@Path("{{PK_NAME}}") {{PK_NAME}}: {{PK_TYPE}}): {{ENTITY}}Dto

    @POST("{{ENDPOINT}}")
    suspend fun create(@Body body: {{ENTITY}}Dto): {{ENTITY}}Dto

    @PUT("{{ENDPOINT}}/{{{PK_NAME}}}")
    suspend fun update(
        @Path("{{PK_NAME}}") {{PK_NAME}}: {{PK_TYPE}},
        @Body body: {{ENTITY}}Dto,
    ): {{ENTITY}}Dto

    @DELETE("{{ENDPOINT}}/{{{PK_NAME}}}")
    suspend fun delete(@Path("{{PK_NAME}}") {{PK_NAME}}: {{PK_TYPE}})
}
"""

MAPPER = """package {{PKG}}.data.mapper

import {{PKG}}.data.local.entity.{{ENTITY}}Entity
import {{PKG}}.data.remote.dto.{{ENTITY}}Dto
import {{PKG}}.domain.model.{{ENTITY}}

fun {{ENTITY}}Dto.toEntity(): {{ENTITY}}Entity = {{ENTITY}}Entity(
{{MAP_ARGS}}
)

fun {{ENTITY}}Entity.toDomain(): {{ENTITY}} = {{ENTITY}}(
{{MAP_ARGS}}
)

fun {{ENTITY}}.toDto(): {{ENTITY}}Dto = {{ENTITY}}Dto(
{{MAP_ARGS}}
)

fun {{ENTITY}}.toEntity(): {{ENTITY}}Entity = {{ENTITY}}Entity(
{{MAP_ARGS}}
)
"""

REPO_IFACE = """package {{PKG}}.domain.repository

import {{PKG}}.domain.model.{{ENTITY}}
import kotlinx.coroutines.flow.Flow

interface {{ENTITY}}Repository {
    fun observeAll(): Flow<List<{{ENTITY}}>>
    fun observeById({{PK_NAME}}: {{PK_TYPE}}): Flow<{{ENTITY}}?>
    suspend fun refresh(): Result<Unit>
    suspend fun create(item: {{ENTITY}}): Result<Unit>
    suspend fun update(item: {{ENTITY}}): Result<Unit>
    suspend fun delete({{PK_NAME}}: {{PK_TYPE}}): Result<Unit>
}
"""

REPO_IMPL = """package {{PKG}}.data.repository

import {{CORE_PKG}}.util.suspendRunCatching
import {{PKG}}.data.local.dao.{{ENTITY}}Dao
import {{PKG}}.data.mapper.toDomain
import {{PKG}}.data.mapper.toDto
import {{PKG}}.data.mapper.toEntity
import {{PKG}}.data.remote.api.{{ENTITY}}Api
import {{PKG}}.domain.model.{{ENTITY}}
import {{PKG}}.domain.repository.{{ENTITY}}Repository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Offline-first: the UI observes Room; network calls write through to Room. */
class {{ENTITY}}RepositoryImpl @Inject constructor(
    private val api: {{ENTITY}}Api,
    private val dao: {{ENTITY}}Dao,
) : {{ENTITY}}Repository {

    override fun observeAll(): Flow<List<{{ENTITY}}>> =
        dao.observeAll().map { list -> list.map { it.toDomain() } }

    override fun observeById({{PK_NAME}}: {{PK_TYPE}}): Flow<{{ENTITY}}?> =
        dao.observeById({{PK_NAME}}).map { it?.toDomain() }

    override suspend fun refresh(): Result<Unit> = suspendRunCatching {
        val remote = api.getAll()
        dao.replaceAll(remote.map { it.toEntity() })
    }

    override suspend fun create(item: {{ENTITY}}): Result<Unit> = suspendRunCatching {
        val saved = api.create(item.toDto())
        dao.upsert(saved.toEntity())
    }

    override suspend fun update(item: {{ENTITY}}): Result<Unit> = suspendRunCatching {
        val saved = api.update(item.{{PK_NAME}}, item.toDto())
        dao.upsert(saved.toEntity())
    }

    override suspend fun delete({{PK_NAME}}: {{PK_TYPE}}): Result<Unit> = suspendRunCatching {
        api.delete({{PK_NAME}})
        dao.deleteById({{PK_NAME}})
    }
}
"""

MODULE = """package {{PKG}}.di

import {{DB_FQCN}}
import {{PKG}}.data.local.dao.{{ENTITY}}Dao
import {{PKG}}.data.remote.api.{{ENTITY}}Api
import {{PKG}}.data.repository.{{ENTITY}}RepositoryImpl
import {{PKG}}.domain.repository.{{ENTITY}}Repository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import retrofit2.Retrofit

@Module
@InstallIn(SingletonComponent::class)
abstract class {{ENTITY}}Module {

    @Binds
    @Singleton
    abstract fun bind{{ENTITY}}Repository(impl: {{ENTITY}}RepositoryImpl): {{ENTITY}}Repository

    companion object {
        @Provides
        @Singleton
        fun provide{{ENTITY}}Api(retrofit: Retrofit): {{ENTITY}}Api =
            retrofit.create({{ENTITY}}Api::class.java)

        @Provides
        fun provide{{ENTITY}}Dao(db: AppDatabase): {{ENTITY}}Dao = db.{{ENTITY_VAR}}Dao()
    }
}
"""

VIEWMODEL = """package {{PKG}}.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import {{PKG}}.domain.model.{{ENTITY}}
import {{PKG}}.domain.repository.{{ENTITY}}Repository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class {{ENTITY}}UiState(
    val items: List<{{ENTITY}}> = emptyList(),
    val isRefreshing: Boolean = false,
    val error: String? = null,
)

@HiltViewModel
class {{ENTITY}}ViewModel @Inject constructor(
    private val repository: {{ENTITY}}Repository,
) : ViewModel() {

    private val isRefreshing = MutableStateFlow(false)
    private val error = MutableStateFlow<String?>(null)

    val uiState: StateFlow<{{ENTITY}}UiState> = combine(
        repository.observeAll(),
        isRefreshing,
        error,
    ) { items, refreshing, err ->
        {{ENTITY}}UiState(items = items, isRefreshing = refreshing, error = err)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = {{ENTITY}}UiState(isRefreshing = true),
    )

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            isRefreshing.value = true
            repository.refresh().onFailure { e -> error.value = e.message ?: "Something went wrong" }
            isRefreshing.value = false
        }
    }

    fun create(item: {{ENTITY}}) = run { repository.create(item) }

    fun update(item: {{ENTITY}}) = run { repository.update(item) }

    fun delete({{PK_NAME}}: {{PK_TYPE}}) = run { repository.delete({{PK_NAME}}) }

    fun errorShown() {
        error.update { null }
    }

    private fun run(block: suspend () -> Result<Unit>) {
        viewModelScope.launch {
            block().onFailure { e -> error.value = e.message ?: "Something went wrong" }
        }
    }
}
"""

SCREEN = """package {{PKG}}.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun {{ENTITY}}Route(viewModel: {{ENTITY}}ViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    {{ENTITY}}Screen(
        state = state,
        onRefresh = viewModel::refresh,
        onDelete = viewModel::delete,
        onErrorShown = viewModel::errorShown,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun {{ENTITY}}Screen(
    state: {{ENTITY}}UiState,
    onRefresh: () -> Unit,
    onDelete: ({{PK_TYPE}}) -> Unit,
    onErrorShown: () -> Unit,
) {
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.error) {
        state.error?.let {
            snackbarHostState.showSnackbar(it)
            onErrorShown()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("{{ENTITY}}") },
                actions = {
                    IconButton(onClick = onRefresh) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh")
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            LazyColumn(Modifier.fillMaxSize()) {
                items(state.items, key = { it.{{PK_NAME}} }) { item ->
                    ListItem(
                        headlineContent = { Text({{HEADLINE}}) },
{{SUPPORTING}}                        trailingContent = {
                            IconButton(onClick = { onDelete(item.{{PK_NAME}}) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete")
                            }
                        },
                    )
                    HorizontalDivider()
                }
            }
            if (state.isRefreshing) {
                LinearProgressIndicator(Modifier.fillMaxWidth())
            }
        }
    }
}
"""

SHARED_RUNCATCHING = """package {{CORE_PKG}}.util

import kotlin.coroutines.cancellation.CancellationException

/** Like runCatching, but never swallows coroutine cancellation. */
suspend inline fun <T> suspendRunCatching(crossinline block: suspend () -> T): Result<T> =
    try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }
"""

# ----------------------------------------------------------------------------


def render(template: str, values: dict) -> str:
    out = template
    for key, val in values.items():
        out = out.replace("{{" + key + "}}", val)
    return out


def lower_first(s: str) -> str:
    return s[:1].lower() + s[1:]


def build_values(spec: dict) -> dict:
    for key in ("package", "entity", "fields"):
        if key not in spec:
            sys.exit(f"spec is missing required key: {key}")

    entity = spec["entity"]
    fields = spec["fields"]
    if not fields:
        sys.exit("spec.fields must not be empty")

    pks = [f for f in fields if f.get("primary")]
    if len(pks) != 1:
        sys.exit("exactly one field must have \"primary\": true")
    pk = pks[0]
    if pk["type"].endswith("?"):
        sys.exit("primary key must not be nullable")

    feature = spec.get("feature", entity.lower())
    base_pkg = spec["package"]
    pkg = f"{base_pkg}.{feature}"
    core_pkg = spec.get("corePackage", f"{base_pkg}.core")
    table = spec.get("table", entity.lower() + "s")
    endpoint = spec.get("endpoint", table)

    imports = "".join(f"import {i}\n" for i in spec.get("imports", []))
    if imports:
        imports = "\n" + imports  # blank line before imports block tail

    ind = "    "
    entity_lines, dto_lines, domain_lines, map_lines = [], [], [], []
    for f in fields:
        name, typ = f["name"], f["type"]
        nullable = typ.endswith("?")
        entity_lines.append(
            ind + ("@PrimaryKey " if f.get("primary") else "")
            + f"val {name}: {typ}" + ("," if True else "")
        )
        json_name = f.get("json")
        ser = f'@SerialName("{json_name}") ' if json_name and json_name != name else ""
        dto_lines.append(ind + f"{ser}val {name}: {typ}" + (" = null," if nullable else ","))
        domain_lines.append(ind + f"val {name}: {typ},")
        map_lines.append(ind + f"{name} = {name},")

    non_pk = [f for f in fields if not f.get("primary")]
    if non_pk:
        headline = f"item.{non_pk[0]['name']}.toString()"
        rest = non_pk[1:]
    else:
        headline = f"item.{pk['name']}.toString()"
        rest = []
    if rest:
        parts = " + \" · \" + ".join(f"item.{r['name']}.toString()" for r in rest)
        supporting = (
            ind * 6 + f"supportingContent = {{ Text({parts}) }},\n"
        )
    else:
        supporting = ""

    return {
        "PKG": pkg,
        "CORE_PKG": core_pkg,
        "ENTITY": entity,
        "ENTITY_VAR": lower_first(entity),
        "TABLE": table,
        "ENDPOINT": endpoint,
        "PK_NAME": pk["name"],
        "PK_TYPE": pk["type"],
        "DB_FQCN": spec.get("database", f"{base_pkg}.core.database.AppDatabase"),
        "IMPORTS": imports,
        "ENTITY_FIELDS": "\n".join(entity_lines),
        "DTO_FIELDS": "\n".join(dto_lines),
        "DOMAIN_FIELDS": "\n".join(domain_lines),
        "MAP_ARGS": "\n".join(map_lines),
        "HEADLINE": headline,
        "SUPPORTING": supporting,
        # extras for path building / messages
        "_feature": feature,
        "_pkg": pkg,
        "_core_pkg": core_pkg,
    }


def main():
    ap = argparse.ArgumentParser(description="Generate a Kotlin feature stack from a JSON spec")
    ap.add_argument("spec", help="path to the JSON spec")
    ap.add_argument("--out", default="app/src/main/java", help="source root (default: app/src/main/java)")
    ap.add_argument("--force", action="store_true", help="overwrite files that already exist")
    args = ap.parse_args()

    spec = json.loads(Path(args.spec).read_text(encoding="utf-8"))
    v = build_values(spec)
    e = v["ENTITY"]
    out = Path(args.out)

    def pkg_dir(pkg: str) -> Path:
        return out.joinpath(*pkg.split("."))

    files = {
        pkg_dir(v["_pkg"]) / "data/local/entity" / f"{e}Entity.kt": ENTITY,
        pkg_dir(v["_pkg"]) / "data/local/dao" / f"{e}Dao.kt": DAO,
        pkg_dir(v["_pkg"]) / "data/remote/dto" / f"{e}Dto.kt": DTO,
        pkg_dir(v["_pkg"]) / "data/remote/api" / f"{e}Api.kt": API,
        pkg_dir(v["_pkg"]) / "data/mapper" / f"{e}Mapper.kt": MAPPER,
        pkg_dir(v["_pkg"]) / "data/repository" / f"{e}RepositoryImpl.kt": REPO_IMPL,
        pkg_dir(v["_pkg"]) / "domain/model" / f"{e}.kt": DOMAIN,
        pkg_dir(v["_pkg"]) / "domain/repository" / f"{e}Repository.kt": REPO_IFACE,
        pkg_dir(v["_pkg"]) / "di" / f"{e}Module.kt": MODULE,
        pkg_dir(v["_pkg"]) / "ui" / f"{e}ViewModel.kt": VIEWMODEL,
        pkg_dir(v["_pkg"]) / "ui" / f"{e}Screen.kt": SCREEN,
        pkg_dir(v["_core_pkg"]) / "util" / "SuspendRunCatching.kt": SHARED_RUNCATCHING,
    }

    for path, tpl in files.items():
        if path.exists() and not args.force:
            print(f"skip   {path} (exists, use --force to overwrite)")
            continue
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text(render(tpl, v), encoding="utf-8")
        print(f"wrote  {path}")

    print(
        f"""
Manual steps for {e}:
  1. Add {e}Entity to @Database(entities = [...]) in {v['DB_FQCN']}
     and add:  abstract fun {v['ENTITY_VAR']}Dao(): {e}Dao
  2. Make sure your app provides a Retrofit instance with the kotlinx.serialization converter.
  3. Hook {e}Route() into your navigation graph.
  4. Bump the Room schema version / add a migration if the database already exists.
"""
    )


if __name__ == "__main__":
    main()
