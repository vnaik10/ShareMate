package com.example.sharemate.util

import android.content.Context
import android.net.Uri
import com.example.sharemate.data.entity.ExpenseEntity
import com.example.sharemate.data.entity.MemberEntity
import com.example.sharemate.data.entity.SpaceEntity
import com.example.sharemate.data.model.ExpenseDto
import com.example.sharemate.data.model.MemberDto
import com.example.sharemate.data.model.SpaceDto
import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.File
import java.io.FileOutputStream
import java.io.InputStreamReader

class ShareManager(private val context: Context) {

    private val gson = Gson()

    suspend fun exportSpaceToJson(
        space: SpaceEntity,
        members: List<MemberEntity>,
        expenses: List<ExpenseEntity>
    ): File = withContext(Dispatchers.IO) {
        val memberDtos = members.map { MemberDto(it.id, it.name) }
        val expenseDtos = expenses.map { expense ->
            ExpenseDto(
                description = expense.description,
                amount = expense.amount,
                originalPaidById = expense.paidById,
                originalPaidForId = expense.paidForId
            )
        }

        val spaceDto = SpaceDto(
            name = space.name,
            numberOfPeople = space.numberOfPeople,
            currencyCode = space.currencyCode,
            currencySymbol = space.currencySymbol,
            members = memberDtos,
            expenses = expenseDtos
        )

        val jsonString = gson.toJson(spaceDto)
        val fileName = "sharemate_${space.name.replace(" ", "_")}_${System.currentTimeMillis()}.json"
        val file = File(context.cacheDir, fileName)
        
        FileOutputStream(file).use { output ->
            output.write(jsonString.toByteArray())
        }
        
        return@withContext file
    }

    suspend fun parseSpaceFromJson(uri: Uri): SpaceDto? = withContext(Dispatchers.IO) {
        try {
            val inputStream = context.contentResolver.openInputStream(uri)
            val reader = BufferedReader(InputStreamReader(inputStream))
            val jsonString = reader.use { it.readText() }
            return@withContext gson.fromJson(jsonString, SpaceDto::class.java)
        } catch (e: Exception) {
            e.printStackTrace()
            return@withContext null
        }
    }
}
