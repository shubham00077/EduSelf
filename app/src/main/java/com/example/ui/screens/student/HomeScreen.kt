package com.example.ui.screens.student

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.BookItem
import com.example.data.model.CategoryItem
import com.example.data.model.HomeBannerSlide
import com.example.data.model.PlatformSettingsItem
import com.example.data.model.ReadingCreditItem
import com.example.data.model.ReadingProgressItem
import com.example.data.model.UserProfile
import com.example.ui.components.BookCard
import com.example.ui.components.BookCoverArt
import com.example.ui.components.BookListRowCard
import com.example.ui.components.FeaturedBookSpotlightCard
import com.example.ui.components.TestAdMobBanner
import com.example.ui.components.categoryIconForKey
import com.example.ui.theme.AcademicGold
import com.example.ui.theme.PrimaryNavy
import kotlinx.coroutines.delay

@Composable
fun HomeScreen(
    user: UserProfile,
    books: List<BookItem>,
    categories: List<CategoryItem>,
    homeBanners: List<HomeBannerSlide>,
    progressList: List<ReadingProgressItem>,
    recentlyViewedIds: List<String>,
    purchasedBookIds: Set<String>,
    credits: ReadingCreditItem?,
    settings: PlatformSettingsItem,
    onSearchClick: () -> Unit,
    onCategoryClick: (String) -> Unit,
    onBookDetailsClick: (String) -> Unit,
    onReadBookClick: (String, Int?) -> Unit
) {
    val firstName = user.fullName.substringBefore(" ").ifBlank { "Student" }
    val featuredBooks = books.filter { it.featured }.ifEmpty { books.take(4) }
    val recentlyAdded = books.sortedByDescending { it.createdAtMillis }.take(6)
    val trendingBooks = books.filter { it.trending }.ifEmpty { books.sortedByDescending { it.readCount }.take(5) }
    val recommendedBooks = books.sortedByDescending { it.ratingAvg }.take(5)
    val continueReading = progressList.mapNotNull { prog ->
        val book = books.firstOrNull { it.id == prog.bookId } ?: return@mapNotNull null
        book to prog
    }
    val recentlyViewed = recentlyViewedIds.mapNotNull { id -> books.firstOrNull { it.id == id } }

    val activeBanners = homeBanners.filter { it.active }.sortedBy { it.displayOrder }
    val bannerPagerState = rememberPagerState(pageCount = { activeBanners.size.coerceAtLeast(1) })
    val pagerState = rememberPagerState(pageCount = { featuredBooks.size.coerceAtLeast(1) })

    LaunchedEffect(activeBanners.size) {
        if (activeBanners.size > 1) {
            while (true) {
                delay(5000L)
                val next = (bannerPagerState.currentPage + 1) % activeBanners.size
                bannerPagerState.animateScrollToPage(next)
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 28.dp)
    ) {
        // Greeting + Search Bar + Pure Image Slider (5s auto-slide, zero text on images) + Study Credit Hero
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Text(
                    text = "Good day, $firstName",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = user.college.ifBlank { "Academic Atelier · Synced with Cloud" },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Elevated Search Bar
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable(onClick = onSearchClick)
                        .testTag("home_search_bar"),
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(18.dp),
                    shadowElevation = 1.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = "Search E-Books",
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "Search titles, authors, subjects, or ISBN...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (activeBanners.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalPager(
                        state = bannerPagerState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(176.dp)
                            .testTag("home_image_slider")
                    ) { idx ->
                        val slide = activeBanners[idx]
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(22.dp))
                                .clickable(enabled = !slide.linkedBookId.isNullOrBlank()) {
                                    slide.linkedBookId?.let { onBookDetailsClick(it) }
                                }
                                .testTag("home_slider_item_${slide.id}")
                        ) {
                            if (!slide.imageUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = slide.imageUrl,
                                    contentDescription = "Library Showcase Slide ${idx + 1}",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Image(
                                    painter = painterResource(id = bannerPresetDrawable(slide.imagePresetKey)),
                                    contentDescription = "Library Showcase Slide ${idx + 1}",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }
                    if (activeBanners.size > 1) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            repeat(activeBanners.size) { index ->
                                val active = bannerPagerState.currentPage == index
                                Box(
                                    modifier = Modifier
                                        .padding(horizontal = 3.dp)
                                        .height(6.dp)
                                        .width(if (active) 20.dp else 6.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (active) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.outline
                                        )
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Study Credit Hero Card
                val bonusSec = credits?.bonusSecondsRemaining ?: 0
                val totalMin = bonusSec / 60
                val baseSec = (settings.rewardMinutesPerAd * 60).coerceAtLeast(60)
                val meterProgress = (bonusSec.toFloat() / baseSec.toFloat()).coerceIn(0f, 1f)

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(148.dp)
                        .clip(RoundedCornerShape(24.dp))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_hero_library_1796574813446),
                        contentDescription = "Academic Library Banner",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        PrimaryNavy.copy(alpha = 0.96f),
                                        PrimaryNavy.copy(alpha = 0.78f),
                                        PrimaryNavy.copy(alpha = 0.45f)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = AcademicGold,
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Timer,
                                        contentDescription = null,
                                        tint = PrimaryNavy,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = if (totalMin > 0) "$totalMin min ad-unlocked time" else "Rewarded ad unlocks reading",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = PrimaryNavy,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Text(
                                text = "${purchasedBookIds.size} owned",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }

                        Column {
                            Text(
                                text = "Curated Academic E-Books",
                                style = MaterialTheme.typography.headlineSmall,
                                color = Color.White
                            )
                            Text(
                                text = "${books.size} published volumes · Watch ad for +${settings.rewardMinutesPerAd}m online reading",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = { meterProgress },
                                color = AcademicGold,
                                trackColor = Color.White.copy(alpha = 0.22f),
                                modifier = Modifier
                                    .fillMaxWidth(0.7f)
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(4.dp))
                            )
                        }
                    }
                }
            }
        }

        // Featured E-Books HorizontalPager Carousel
        if (featuredBooks.isNotEmpty()) {
            item {
                SectionHeader("Featured E-Books", "Editorial picks for your courses")
                HorizontalPager(
                    state = pagerState,
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    pageSpacing = 12.dp
                ) { page ->
                    val book = featuredBooks[page]
                    FeaturedBookSpotlightCard(
                        book = book,
                        isPurchased = purchasedBookIds.contains(book.id),
                        onOpenDetails = { onBookDetailsClick(book.id) },
                        onReadNow = { onReadBookClick(book.id, null) }
                    )
                }
                if (featuredBooks.size > 1) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        repeat(featuredBooks.size) { index ->
                            val active = pagerState.currentPage == index
                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 3.dp)
                                    .height(6.dp)
                                    .width(if (active) 20.dp else 6.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (active) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.outline
                                    )
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
            }
        }

        // Continue Reading
        if (continueReading.isNotEmpty()) {
            item {
                SectionHeader("Continue Reading", "Pick up right where you paused")
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    continueReading.take(3).forEach { (book, prog) ->
                        val frac = (prog.currentPage + 1).toFloat() / prog.totalPages.coerceAtLeast(1)
                        BookListRowCard(
                            book = book,
                            isPurchased = purchasedBookIds.contains(book.id),
                            progressFraction = frac,
                            onClick = { onBookDetailsClick(book.id) },
                            onPrimaryAction = { onReadBookClick(book.id, prog.currentPage) },
                            primaryActionLabel = "Resume p.${prog.currentPage + 1}"
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
            }
        }

        // Popular Categories
        if (categories.isNotEmpty()) {
            item {
                SectionHeader("Popular Categories", "Browse by academic discipline")
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(categories.take(12), key = { it.id }) { cat ->
                        AssistChip(
                            onClick = { onCategoryClick(cat.id) },
                            label = { Text(cat.name) },
                            shape = RoundedCornerShape(12.dp),
                            colors = AssistChipDefaults.assistChipColors(
                                containerColor = MaterialTheme.colorScheme.surface
                            ),
                            leadingIcon = {
                                Icon(
                                    imageVector = categoryIconForKey(cat.iconKey),
                                    contentDescription = cat.name,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
            }
        }

        // Trending E-Books
        if (trendingBooks.isNotEmpty()) {
            item {
                SectionHeader("Trending E-Books", "Most read across universities")
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(trendingBooks, key = { "trend_${it.id}" }) { book ->
                        BookCard(
                            book = book,
                            isPurchased = purchasedBookIds.contains(book.id),
                            onOpenDetails = { onBookDetailsClick(book.id) },
                            onReadNow = { onReadBookClick(book.id, null) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
            }
        }

        // Recently Added
        if (recentlyAdded.isNotEmpty()) {
            item {
                SectionHeader("Recently Added", "Fresh syllabus editions")
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(recentlyAdded, key = { "recent_${it.id}" }) { book ->
                        BookCard(
                            book = book,
                            isPurchased = purchasedBookIds.contains(book.id),
                            onOpenDetails = { onBookDetailsClick(book.id) },
                            onReadNow = { onReadBookClick(book.id, null) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
            }
        }

        // Recommended Books
        if (recommendedBooks.isNotEmpty()) {
            item {
                SectionHeader("Recommended For You", "Highest rated study companions")
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    recommendedBooks.take(3).forEach { book ->
                        BookListRowCard(
                            book = book,
                            isPurchased = purchasedBookIds.contains(book.id),
                            onClick = { onBookDetailsClick(book.id) },
                            onPrimaryAction = { onReadBookClick(book.id, null) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
            }
        }

        // Recently Viewed
        if (recentlyViewed.isNotEmpty()) {
            item {
                SectionHeader("Recently Viewed", "Your browsing trail")
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(recentlyViewed, key = { "viewed_${it.id}" }) { book ->
                        Card(
                            modifier = Modifier
                                .width(134.dp)
                                .clickable { onBookDetailsClick(book.id) },
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                        ) {
                            Column(modifier = Modifier.padding(8.dp)) {
                                BookCoverArt(
                                    book = book,
                                    isPurchased = purchasedBookIds.contains(book.id),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(142.dp)
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
        }

        // Banner Advertisement
        if (settings.bannerAdsEnabled && settings.bannerOnHome) {
            item {
                TestAdMobBanner(
                    adUnitId = settings.bannerAdUnitId,
                    placementLabel = "Home"
                )
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String, subtitle: String) {
    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

fun bannerPresetDrawable(key: String): Int = when (key) {
    "cover_cs" -> R.drawable.img_cover_cs_1796574814619
    "cover_science" -> R.drawable.img_cover_science_1796574816567
    "empty_library" -> R.drawable.img_empty_library_1796574815158
    "launcher_crest" -> R.drawable.img_launcher_crest_1796574774997
    else -> R.drawable.img_hero_library_1796574813446
}
