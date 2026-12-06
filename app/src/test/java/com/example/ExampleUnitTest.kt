package com.example

import com.example.data.remote.StarterCatalogData
import com.example.ui.viewmodel.ExploreFilterState
import com.example.ui.viewmodel.PriceFilter
import com.example.ui.viewmodel.SortOption
import com.example.ui.viewmodel.filterAndSortBooks
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun starterCatalog_filtersAndSortsCorrectly() {
        val books = StarterCatalogData.starterBooks()
        assertEquals(8, books.size)

        val freeBooks = filterAndSortBooks(
            books,
            ExploreFilterState(priceFilter = PriceFilter.FREE, sortOption = SortOption.ALPHABETICAL)
        )
        assertTrue(freeBooks.isNotEmpty())
        assertTrue(freeBooks.all { it.freeDownload || it.downloadPriceInr == 0 })

        val kotlinSearch = filterAndSortBooks(
            books,
            ExploreFilterState(query = "Compose")
        )
        assertEquals(1, kotlinSearch.size)
        assertEquals("book_kotlin", kotlinSearch.first().id)
    }
}
