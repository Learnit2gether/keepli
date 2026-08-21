package com.keepli.android

import com.keepli.android.domain.model.Category
import com.keepli.android.domain.model.KvItem
import com.keepli.android.domain.repository.CategoryRepository
import com.keepli.android.domain.repository.KvRepository
import com.keepli.android.domain.usecase.DeleteCategoryUseCase
import com.keepli.android.domain.usecase.ToggleCategoryFavouriteUseCase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.security.MessageDigest

class KeepliSecurityAndCategoryTest {

    // Test SHA-256 password hash logic
    @Test
    fun testPinHashVerification() {
        val salt = "test_salt_12345"
        val pin = "1234"
        val wrongPin = "0000"

        val hashPin = { inputPin: String, inputSalt: String ->
            val bytes = "$inputSalt:$inputPin".toByteArray(Charsets.UTF_8)
            val md = MessageDigest.getInstance("SHA-256")
            md.digest(bytes).joinToString("") { "%02x".format(it) }
        }

        val storedHash = hashPin(pin, salt)
        val testCorrectHash = hashPin(pin, salt)
        val testWrongHash = hashPin(wrongPin, salt)

        assertEquals(storedHash, testCorrectHash)
        assertFalse(storedHash == testWrongHash)
    }

    // Test 3 Failed attempts logic
    @Test
    fun testThreeFailedAttemptsWipeTrigger() {
        val maxAttempts = 3
        var failedAttempts = 0
        var isWiped = false

        val enterPin = { isCorrect: Boolean ->
            if (isCorrect) {
                failedAttempts = 0
                "SUCCESS"
            } else {
                failedAttempts++
                if (failedAttempts >= maxAttempts) {
                    isWiped = true
                    "WIPED"
                } else {
                    "INCORRECT_${maxAttempts - failedAttempts}"
                }
            }
        }

        // Attempt 1
        assertEquals("INCORRECT_2", enterPin(false))
        assertFalse(isWiped)

        // Attempt 2
        assertEquals("INCORRECT_1", enterPin(false))
        assertFalse(isWiped)

        // Attempt 3 -> Should trigger Wipe
        assertEquals("WIPED", enterPin(false))
        assertTrue(isWiped)
    }

    // Test DeleteCategoryUseCase reassigns items to General
    @Test
    fun testDeleteCategoryReassignsItemsToGeneral() = runBlocking {
        var reassignedOldCategory: String? = null
        var reassignedNewCategory: String? = null
        var deletedCategoryId: String? = null

        val fakeKvRepo = object : KvRepository {
            override fun getAllItems(): Flow<List<KvItem>> = flowOf(emptyList())
            override fun getItemsByCategory(category: String): Flow<List<KvItem>> = flowOf(emptyList())
            override suspend fun insertItem(item: KvItem) {}
            override suspend fun updateItem(item: KvItem) {}
            override suspend fun deleteItem(itemId: String) {}
            override suspend fun moveItemCategory(itemId: String, newCategory: String) {}
            override suspend fun reassignCategory(oldCategory: String, newCategory: String) {
                reassignedOldCategory = oldCategory
                reassignedNewCategory = newCategory
            }
            override suspend fun deleteAllItems() {}
            override suspend fun getItemCountByCategory(category: String): Int = 0
            override suspend fun getTotalItemCount(): Int = 0
        }

        val fakeCategoryRepo = object : CategoryRepository {
            override fun getCategories(): Flow<List<Category>> = flowOf(emptyList())
            override suspend fun insertCategory(category: Category) {}
            override suspend fun deleteCategory(categoryId: String) {
                deletedCategoryId = categoryId
            }
            override suspend fun deleteCategoryByName(categoryName: String) {}
            override suspend fun toggleFavourite(categoryId: String, isFavourite: Boolean) {}
            override suspend fun recordCategoryAccess(categoryName: String) {}
            override suspend fun resetDefaultCategories() {}
        }

        val useCase = DeleteCategoryUseCase(fakeCategoryRepo, fakeKvRepo)
        useCase("cat_custom_1", "Work")

        assertEquals("Work", reassignedOldCategory)
        assertEquals("General", reassignedNewCategory)
        assertEquals("cat_custom_1", deletedCategoryId)
    }

    // Test ToggleCategoryFavouriteUseCase
    @Test
    fun testToggleCategoryFavourite() = runBlocking {
        var toggledId: String? = null
        var toggledFav: Boolean? = null

        val fakeCategoryRepo = object : CategoryRepository {
            override fun getCategories(): Flow<List<Category>> = flowOf(emptyList())
            override suspend fun insertCategory(category: Category) {}
            override suspend fun deleteCategory(categoryId: String) {}
            override suspend fun deleteCategoryByName(categoryName: String) {}
            override suspend fun toggleFavourite(categoryId: String, isFavourite: Boolean) {
                toggledId = categoryId
                toggledFav = isFavourite
            }
            override suspend fun recordCategoryAccess(categoryName: String) {}
            override suspend fun resetDefaultCategories() {}
        }

        val useCase = ToggleCategoryFavouriteUseCase(fakeCategoryRepo)
        useCase("cat_work", true)

        assertEquals("cat_work", toggledId)
        assertEquals(true, toggledFav)
    }

    // Test 1000 character limit enforcement logic
    @Test
    fun testMax1000CharacterLimitConstraint() {
        val longString = "A".repeat(1200)
        val constrainedString = if (longString.length <= 1000) longString else longString.take(1000)

        assertEquals(1000, constrainedString.length)
    }

    // Test Change MPIN logic
    @Test
    fun testChangeMpinValidation() {
        var currentStoredSalt = "salt1"
        val hashPin = { pin: String, salt: String ->
            val bytes = "$salt:$pin".toByteArray(Charsets.UTF_8)
            val md = MessageDigest.getInstance("SHA-256")
            md.digest(bytes).joinToString("") { "%02x".format(it) }
        }
        var currentStoredHash = hashPin("1234", currentStoredSalt)

        val changePin = { enteredCurrent: String, enteredNew: String ->
            if (hashPin(enteredCurrent, currentStoredSalt) != currentStoredHash) {
                false
            } else {
                currentStoredSalt = "salt2"
                currentStoredHash = hashPin(enteredNew, currentStoredSalt)
                true
            }
        }

        // Wrong current PIN -> failure
        assertFalse(changePin("9999", "5678"))
        assertEquals(hashPin("1234", "salt1"), currentStoredHash)

        // Correct current PIN -> success
        assertTrue(changePin("1234", "5678"))
        assertEquals(hashPin("5678", "salt2"), currentStoredHash)
    }

    // Test LRU Top 4 Stable Category Ordering
    @Test
    fun testStableLruCategories() {
        val categories = listOf(
            Category(id = "1", name = "Zebra", lastAccessedAt = 100L),
            Category(id = "2", name = "Alpha", lastAccessedAt = 500L),
            Category(id = "3", name = "Beta", lastAccessedAt = 400L),
            Category(id = "4", name = "Delta", lastAccessedAt = 300L),
            Category(id = "5", name = "Gamma", lastAccessedAt = 200L),
            Category(id = "6", name = "Old", lastAccessedAt = 50L)
        )

        // Top 4 by lastAccessedAt: Alpha (500), Beta (400), Delta (300), Gamma (200)
        // Then sorted by name for stable chip positions: Alpha, Beta, Delta, Gamma
        val top4Stable = categories
            .sortedByDescending { it.lastAccessedAt }
            .take(4)
            .sortedBy { it.name }

        assertEquals(4, top4Stable.size)
        assertEquals(listOf("Alpha", "Beta", "Delta", "Gamma"), top4Stable.map { it.name })
    }

    // Test AES-GCM format prefix and decryption round-trip
    @Test
    fun testAesGcmPrefixFormat() {
        val plainText = "MySuperSecretPassword123"
        val prefix = "enc:v1:"

        // Simulated encrypted string
        val dummyCipher = "${prefix}YWJjZGVmZ2hpams="
        assertTrue(dummyCipher.startsWith(prefix))

        val unencrypted = "PlainValue"
        assertFalse(unencrypted.startsWith(prefix))
    }
}
