package com.example.emploigo.ui.map

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.AnchoredDraggableDefaults
import androidx.compose.foundation.gestures.AnchoredDraggableState
import androidx.compose.foundation.gestures.DraggableAnchors
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.anchoredDraggable
import androidx.compose.foundation.gestures.animateTo
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.emploigo.R
import com.example.emploigo.data.LoadFailure
import com.example.emploigo.data.model.EstablishmentSummary
import com.example.emploigo.ui.components.EstablishmentRow
import com.example.emploigo.ui.components.FilterCountButton
import com.example.emploigo.ui.establishment.haversineMeters
import com.example.emploigo.ui.theme.AppTheme
import com.example.emploigo.ui.theme.EmploiGoTheme
import com.example.emploigo.ui.theme.Inter
import com.example.emploigo.ui.theme.JetBrainsMono
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch
import org.maplibre.spatialk.geojson.Position
import kotlin.math.roundToInt

private val SheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)

/** Hauteur visible du volet replié : poignée et « Entreprises (N) ». */
private val PEEK_HEIGHT = 72.dp

/** Vitesse (par seconde) au-delà de laquelle un lancer change de hauteur. */
private val FLING_THRESHOLD = 125.dp

/** Quand il reste moins de lignes que ça sous l'écran, la page suivante est demandée. */
private const val PREFETCH_ROWS = 5

/**
 * Volet « Entreprises » de la carte, qui suit le doigt et se pose à trois hauteurs :
 * replié (écran 10 : poignée et « Entreprises (N) »), à mi-hauteur (la carte reste visible
 * au-dessus), ou complet (écran 11). Tirer la liste vers le haut monte d'abord le volet, puis la
 * fait défiler ; la tirer vers le bas, une fois en haut de la liste, descend le volet.
 * Toucher une ligne ouvre la page entreprise.
 *
 * Le volet occupe toute la place qu'on lui donne (entre l'en-tête et la barre du bas) et glisse
 * dedans ; hors du volet, les gestes vont à la carte.
 *
 * Le bouton « Filtres · N » ouvre l'écran 14 (US #33).
 *
 * @param count nombre d'entreprises de la zone visible.
 * @param filterCount nombre de filtres actifs (0 : aucun).
 * @param userPosition position du jeune s'il l'a partagée (distance de chaque ligne), sinon null.
 */
@Composable
fun CompaniesSheet(
    list: CompanyList,
    count: Int,
    favorites: Set<String>,
    userPosition: Position?,
    onIntent: (MapIntent) -> Unit,
    modifier: Modifier = Modifier,
    filterCount: Int = 0,
) {
    val colors = EmploiGoTheme.colors
    val scope = rememberCoroutineScope()
    val sheet = remember { AnchoredDraggableState(list.position) }
    // Gardé à travers la page entreprise : au retour, la liste est au même endroit.
    val listState = rememberLazyListState()
    val position by rememberUpdatedState(list.position)

    // Le volet s'est posé (glissé ou lancé) : on prévient le ViewModel.
    LaunchedEffect(sheet) {
        snapshotFlow { sheet.settledValue }
            .distinctUntilChanged()
            .collect { settled -> if (settled != position) onIntent(MapIntent.ListPositionChanged(settled)) }
    }
    // Le ViewModel demande une autre hauteur (retour système, rotation) : on y va en douceur.
    LaunchedEffect(list.position) {
        if (sheet.anchors.size > 0 && sheet.settledValue != list.position) sheet.animateTo(list.position)
    }

    // Nouvelle zone (la carte a bougé) : la liste repart du haut. Pas au simple retour de la fiche.
    var shownBounds by rememberSaveable { mutableStateOf(list.bounds?.let(::zoneKey)) }
    LaunchedEffect(list.bounds) {
        val bounds = list.bounds?.let(::zoneKey)
        if (bounds != shownBounds) {
            shownBounds = bounds
            listState.scrollToItem(0)
        }
    }

    // Fin de liste proche : page suivante.
    LaunchedEffect(listState, list.items.size) {
        snapshotFlow {
            val last = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
            last >= list.items.size - PREFETCH_ROWS
        }
            .distinctUntilChanged()
            .filter { it }
            .collect { onIntent(MapIntent.ListEndReached) }
    }

    val fling = AnchoredDraggableDefaults.flingBehavior(sheet)
    // Au-delà de cette vitesse, un lancer va à la hauteur suivante dans son sens (sinon : la plus proche).
    val flingThreshold = with(LocalDensity.current) { FLING_THRESHOLD.toPx() }
    val nestedScroll = remember(sheet, flingThreshold) { SheetNestedScroll(sheet, flingThreshold) }

    BoxWithConstraints(modifier.clipToBounds()) {
        val fullPx = constraints.maxHeight.toFloat()
        val peekPx = with(LocalDensity.current) { PEEK_HEIGHT.toPx() }
        // Décalage depuis le haut de la place disponible : 0 = complet.
        val anchors = remember(fullPx, peekPx) {
            DraggableAnchors {
                SheetPosition.FULL at 0f
                SheetPosition.HALF at fullPx / 2f
                SheetPosition.COLLAPSED at (fullPx - peekPx).coerceAtLeast(0f)
            }
        }
        LaunchedEffect(anchors) { sheet.updateAnchors(anchors, sheet.targetValue) }
        // Avant la première mesure, l'ancre de la position demandée.
        val offsetPx = sheet.offset.takeUnless { it.isNaN() } ?: anchors.positionOf(list.position)
        // Pour atteindre le bas de la liste même à mi-hauteur : marge égale à la partie cachée.
        val hiddenDp = with(LocalDensity.current) { anchors.positionOf(sheet.settledValue).toDp() }

        Column(
            Modifier
                .offset { IntOffset(0, offsetPx.roundToInt()) }
                .fillMaxSize()
                .background(colors.bg, SheetShape)
                .nestedScroll(nestedScroll)
                .anchoredDraggable(sheet, Orientation.Vertical, flingBehavior = fling),
        ) {
            SheetHeader(list.position, count, filterCount, onFilters = { onIntent(MapIntent.FiltersClicked) }) {
                // Toucher la poignée : replié → mi-hauteur → complet → replié.
                val next = when (sheet.settledValue) {
                    SheetPosition.COLLAPSED -> SheetPosition.HALF
                    SheetPosition.HALF -> SheetPosition.FULL
                    SheetPosition.FULL -> SheetPosition.COLLAPSED
                }
                scope.launch { sheet.animateTo(next) }
            }
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 16.dp + hiddenDp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f),
            ) {
                items(list.items, key = { it.siret }) { item ->
                    EstablishmentRow(
                        name = item.name,
                        sector = item.sector,
                        isFavorite = item.siret in favorites,
                        distanceMeters = distanceTo(userPosition, item),
                        onClick = { onIntent(MapIntent.ListItemClicked(item.siret)) },
                        onFavoriteClick = { onIntent(MapIntent.ListFavoriteToggled(item.siret)) },
                    )
                }
                item(key = "footer") { ListFooter(list, filtered = filterCount > 0, onIntent) }
            }
        }
    }
}

/**
 * Enchaîne le défilement de la liste et le glissement du volet, comme une feuille du bas Material :
 * vers le haut, le volet monte avant que la liste défile ; vers le bas, la liste revient en haut
 * avant que le volet descende. Un lancer termine le mouvement jusqu'à la hauteur la plus proche.
 */
private class SheetNestedScroll(
    private val sheet: AnchoredDraggableState<SheetPosition>,
    private val flingThreshold: Float,
) : NestedScrollConnection {
    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        val delta = available.y
        return if (delta < 0 && source == NestedScrollSource.UserInput) Offset(0f, sheet.dispatchRawDelta(delta)) else Offset.Zero
    }

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset =
        if (source == NestedScrollSource.UserInput) Offset(0f, sheet.dispatchRawDelta(available.y)) else Offset.Zero

    override suspend fun onPreFling(available: Velocity): Velocity {
        val velocity = available.y
        // Volet pas encore en haut : le lancer vers le haut le monte, la liste ne bouge pas.
        return if (velocity < 0 && sheet.offset > sheet.anchors.minPosition()) {
            settle(velocity)
            available
        } else {
            Velocity.Zero
        }
    }

    override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
        settle(available.y)
        return available
    }

    /**
     * Pose le volet après un lancer : vite, sur la hauteur suivante dans le sens du geste ;
     * lentement, sur la plus proche. (L'ancien settle(vitesse) de Compose plante sans seuils.)
     */
    private suspend fun settle(velocity: Float) {
        val offset = sheet.offset.takeUnless { it.isNaN() } ?: return
        val target = if (kotlin.math.abs(velocity) > flingThreshold) {
            // Vitesse positive = vers le bas = décalage qui grandit.
            sheet.anchors.closestAnchor(offset, velocity > 0)
        } else {
            sheet.anchors.closestAnchor(offset)
        } ?: return
        sheet.animateTo(target)
    }
}

/** Clé d'une zone arrondie au mètre près (voir [sameZone]). */
private fun zoneKey(box: org.maplibre.spatialk.geojson.BoundingBox): String =
    listOf(box.west, box.south, box.east, box.north).joinToString(",") { String.format(java.util.Locale.US, "%.5f", it) }

/** Poignée et titre ; on les touche pour changer de hauteur (le glissement passe par le volet). */
@Composable
private fun SheetHeader(position: SheetPosition, count: Int, filterCount: Int, onFilters: () -> Unit, onToggle: () -> Unit) {
    val colors = EmploiGoTheme.colors
    val label = stringResource(if (position == SheetPosition.FULL) R.string.companies_collapse else R.string.companies_expand)
    Column(Modifier.fillMaxWidth().clickable(onClickLabel = label, onClick = onToggle)) {
        // Poignée en chevron : vers le bas quand le volet est complet, vers le haut sinon.
        Box(Modifier.fillMaxWidth().padding(top = 4.dp), contentAlignment = Alignment.Center) {
            Icon(
                if (position == SheetPosition.FULL) Icons.Filled.KeyboardArrowDown else Icons.Filled.KeyboardArrowUp,
                contentDescription = null,
                tint = colors.text,
                modifier = Modifier.width(40.dp).height(28.dp),
            )
        }
        Row(Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, bottom = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.companies_title, count),
                color = colors.text,
                fontFamily = JetBrainsMono,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 18.sp,
                modifier = Modifier.weight(1f).semantics { heading() },
            )
            FilterCountButton(count = filterCount, onClick = onFilters)
        }
    }
}

/**
 * Sous la liste : chargement, erreur avec « Réessayer », ou zone vide. Avec des filtres, une liste
 * vide propose de les supprimer.
 */
@Composable
private fun ListFooter(list: CompanyList, filtered: Boolean, onIntent: (MapIntent) -> Unit) {
    val colors = EmploiGoTheme.colors
    Box(Modifier.fillMaxWidth().padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
        when {
            list.loading -> CircularProgressIndicator(color = colors.primary, modifier = Modifier.size(28.dp))
            list.failure != null -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(stringResource(failureMessage(list.failure)), color = colors.text, fontFamily = Inter, fontSize = 14.sp, textAlign = TextAlign.Center)
                TextButton(onClick = { onIntent(MapIntent.ListRetry) }) {
                    Text(stringResource(R.string.map_retry), color = colors.primary, fontFamily = Inter, fontWeight = FontWeight.SemiBold)
                }
            }
            list.items.isEmpty() && list.page >= 0 && filtered -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    stringResource(R.string.filters_no_result),
                    color = colors.text,
                    fontFamily = Inter,
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 24.dp),
                )
                TextButton(onClick = { onIntent(MapIntent.AllFiltersCleared) }) {
                    Text(stringResource(R.string.filters_clear_all), color = colors.primary, fontFamily = Inter, fontWeight = FontWeight.SemiBold)
                }
            }
            list.items.isEmpty() && list.page >= 0 -> Text(
                stringResource(R.string.companies_empty),
                color = colors.textSecondary,
                fontFamily = Inter,
                fontSize = 14.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 24.dp),
            )
        }
    }
}

private fun failureMessage(failure: LoadFailure): Int = when (failure) {
    LoadFailure.OFFLINE -> R.string.companies_error_offline
    else -> R.string.companies_error
}

/** Distance du jeune à l'entreprise, si les deux positions sont connues. */
private fun distanceTo(user: Position?, item: EstablishmentSummary): Int? {
    if (user == null || item.latitude == null || item.longitude == null) return null
    return haversineMeters(user.latitude, user.longitude, item.latitude, item.longitude).roundToInt()
}

@Preview(widthDp = 393, heightDp = 600)
@Composable
private fun CompaniesSheetPreview() {
    val items = listOf(
        EstablishmentSummary("1", "TechNova", "IT_DIGITAL", "Dijon", 5.04, 47.32),
        EstablishmentSummary("2", "AutoPro", "AUTOMOTIVE", "Dijon", 5.05, 47.33),
        EstablishmentSummary("3", "LogiPlus", "TRANSPORT_LOGISTICS", "Dijon", 5.06, 47.31),
    )
    EmploiGoTheme(appTheme = AppTheme.V2_SOMBRE) {
        CompaniesSheet(
            list = CompanyList(position = SheetPosition.FULL, items = items, total = 3, page = 0),
            count = 3,
            filterCount = 2,
            favorites = setOf("1"),
            userPosition = Position(longitude = 5.041, latitude = 47.322),
            onIntent = {},
        )
    }
}
