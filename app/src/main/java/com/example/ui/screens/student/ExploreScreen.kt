package com.example.ui.screens.student

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.BookItem
import com.example.data.model.CategoryItem
import com.example.data.model.PlatformSettingsItem
import com.example.data.model.SubcategoryItem
import com.example.ui.components.BookListRowCard
import com.example.ui.components.EmptyStateView
import com.example.ui.components.TestAdMobBanner
import com.example.ui.components.categoryIconForKey
import com.example.ui.viewmodel.ExploreFilterState
import com.example.ui.viewmodel.PriceFilter
import com.example.ui.viewmodel.SortOption

@Composable
fun ExploreScreen(
    books: List<BookItem>,
    categories: List<CategoryItem>,
    subcategories: List<SubcategoryItem>,
    filterState: ExploreFilterState,
    purchasedBookIds: Set<String>,
    settings: PlatformSettingsItem,
    onQueryChange: (String) -> Unit,
    onSelectCategory: (String?) -> Unit,
    onSelectSubcategory: (String?) -> Unit,
    onSelectPriceFilter: (PriceFilter) -> Unit,
    onSelectSortOption: (SortOption) -> Unit,
    onClearFilters: () -> Unit,
    onBookDetailsClick: (String) -> Unit,
    onReadBookClick: (String) -> Unit
) {
    var showSortMenu by remember { mutableStateOf(false) }
    val matchingSubcategories = remember(filterState.selectedCategoryId, subcategories) {
        if (filterState.selectedCategoryId == null) {
            emptyList()
        } else {
            subcategories.filter { it.categoryId == filterState.selectedCategoryId && it.enabled }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text(
                text = "Explore Library",
                style = MaterialTheme.typography.headlineMedium
            )
            Text(
                text = "Discover books by subject, author, ISBN, or topic",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = filterState.query,
                onValueChange = onQueryChange,
                placeholder = { Text("Search title, author, subject, keywords, ISBN...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (filterState.query.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(Icons.Filled.Clear, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("explore_search_input")
            )
        }

        // Dynamic Categories strip
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                FilterChip(
                    selected = filterState.selectedCategoryId == null,
                    onClick = { onSelectCategory(null) },
                    label = { Text("All Subjects") }
                )
            }
            items(categories, key = { it.id }) { category ->
                FilterChip(
                    selected = filterState.selectedCategoryId == category.id,
                    onClick = {
                        onSelectCategory(
                            if (filterState.selectedCategoryId == category.id) null else category.id
                        )
                    },
                    label = { Text(category.name) },
                    leadingIcon = {
                        Icon(
                            imageVector = categoryIconForKey(category.iconKey),
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                )
            }
        }

        // Subcategories strip if category selected
        if (matchingSubcategories.isNotEmpty()) {
            Spacer(modifier = Modifier.height(4.dp))
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(matchingSubcategories, key = { it.id }) { sub ->
                    FilterChip(
                        selected = filterState.selectedSubcategory == sub.name,
                        onClick = {
                            onSelectSubcategory(
                                if (filterState.selectedSubcategory == sub.name) null else sub.name
                            )
                        },
                        label = { Text(sub.name) }
                    )
                }
            }
        }

        // Price filter + Sort bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                PriceFilter.entries.forEach { pf ->
                    FilterChip(
                        selected = filterState.priceFilter == pf,
                        onClick = { onSelectPriceFilter(pf) },
                        label = { Text(pf.label) }
                    )
                }
            }

            Column {
                OutlinedButton(
                    onClick = { showSortMenu = true },
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.Sort, contentDescription = "Sort", modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.padding(horizontal = 3.dp))
                    Text(filterState.sortOption.label, style = MaterialTheme.typography.labelMedium)
                }
                DropdownMenu(expanded = showSortMenu, onDismissRequest = { showSortMenu = false }) {
                    SortOption.entries.forEach { option ->
                        DropdownMenuItem(
                            text = { Text(option.label) },
                            onClick = {
                                onSelectSortOption(option)
                                showSortMenu = false
                            }
                        )
                    }
                }
            }
        }

        Text(
            text = "${books.size} books matching filters",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
        )

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (books.isEmpty()) {
                item {
                    EmptyStateView(
                        title = "No matching E-Books",
                        subtitle = "Try clearing filters or searching by a broader keyword.",
                        actionLabel = "Reset Filters",
                        onAction = onClearFilters
                    )
                }
            } else {
                items(books, key = { it.id }) { book ->
                    BookListRowCard(
                        book = book,
                        isPurchased = purchasedBookIds.contains(book.id),
                        onClick = { onBookDetailsClick(book.id) },
                        onPrimaryAction = { onReadBookClick(book.id) }
                    )
                }
            }

            if (settings.bannerAdsEnabled && settings.bannerOnExplore) {
                item {
                    TestAdMobBanner(
                        adUnitId = settings.bannerAdUnitId,
                        placementLabel = "Explore & Search"
                    )
                }
            }
        }
    }
}
