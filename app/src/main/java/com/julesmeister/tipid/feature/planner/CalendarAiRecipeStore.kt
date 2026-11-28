package com.julesmeister.tipid.feature.planner

import android.content.Context
import com.julesmeister.tipid.domain.model.PantryUnit
import com.julesmeister.tipid.feature.home.PantryRecipe
import com.julesmeister.tipid.feature.home.PantryRecipeIngredient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

/** Device-local store for recipes that came with an AI meal plan. */
internal object CalendarAiRecipeStore {
    private const val FILE = "tipid_ai_recipes"
    private const val KEY = "recipes"
    private const val LIMIT = 200
    private val state = MutableStateFlow<List<PantryRecipe>>(emptyList())
    private var loaded = false

    val recipes: StateFlow<List<PantryRecipe>> = state.asStateFlow()

    @Synchronized
    fun load(context: Context) {
        if (loaded) return
        loaded = true
        val raw = context.applicationContext
            .getSharedPreferences(FILE, Context.MODE_PRIVATE)
            .getString(KEY, null) ?: return
        state.value = runCatching { decode(raw) }.getOrDefault(emptyList())
    }

    fun current(context: Context): List<PantryRecipe> {
        load(context)
        return state.value
    }

    @Synchronized
    fun save(context: Context, recipes: List<PantryRecipe>) {
        if (recipes.isEmpty()) return
        load(context)
        val incoming = recipes.associateBy { it.id }
        val merged = (state.value.filterNot { it.id in incoming } + incoming.values).takeLast(LIMIT)
        state.value = merged
        context.applicationContext
            .getSharedPreferences(FILE, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY, encode(merged))
            .apply()
    }

    /** Removes the interim store once its recipes are safely in Room. */
    @Synchronized
    fun clear(context: Context) {
        state.value = emptyList()
        context.applicationContext
            .getSharedPreferences(FILE, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY)
            .apply()
    }

    private fun encode(recipes: List<PantryRecipe>): String {
        val array = JSONArray()
        recipes.forEach { array.put(toJson(it)) }
        return array.toString()
    }

    private fun decode(raw: String): List<PantryRecipe> {
        val array = JSONArray(raw)
        val out = mutableListOf<PantryRecipe>()
        for (index in 0 until array.length()) {
            val item = array.optJSONObject(index) ?: continue
            val recipe = runCatching { fromJson(item) }.getOrNull() ?: continue
            out.add(recipe)
        }
        return out
    }

    private fun toJson(recipe: PantryRecipe): JSONObject {
        val ingredients = JSONArray()
        recipe.ingredients.forEach { ingredient ->
            ingredients.put(
                JSONObject()
                    .put("key", ingredient.productKey)
                    .put("name", ingredient.displayName)
                    .put("quantity", ingredient.quantity)
                    .put("unit", ingredient.unit.name)
                    .put("optional", ingredient.optional)
            )
        }
        val steps = JSONArray()
        recipe.steps.forEach { steps.put(it) }
        return JSONObject()
            .put("id", recipe.id)
            .put("name", recipe.name)
            .put("category", recipe.category)
            .put("servings", recipe.servings)
            .put("seed", recipe.artworkSeed)
            .put("ingredients", ingredients)
            .put("steps", steps)
    }

    private fun fromJson(item: JSONObject): PantryRecipe {
        val ingredientsJson = item.getJSONArray("ingredients")
        val ingredients = (0 until ingredientsJson.length()).map { index ->
            val row = ingredientsJson.getJSONObject(index)
            PantryRecipeIngredient(
                productKey = row.getString("key"),
                displayName = row.getString("name"),
                quantity = row.getDouble("quantity"),
                unit = PantryUnit.valueOf(row.getString("unit")),
                optional = row.optBoolean("optional", false)
            )
        }
        val stepsJson = item.getJSONArray("steps")
        val steps = (0 until stepsJson.length()).map { stepsJson.getString(it) }
        return PantryRecipe(
            id = item.getString("id"),
            name = item.getString("name"),
            category = item.optString("category", "AI suggestion"),
            servings = item.getInt("servings"),
            artworkSeed = item.optInt("seed", 0),
            ingredients = ingredients,
            steps = steps
        )
    }
}
