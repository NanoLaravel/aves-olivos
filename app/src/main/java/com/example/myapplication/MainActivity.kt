package com.example.myapplication

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.ui.theme.MyApplicationTheme
import org.json.JSONObject

// Modelo de datos para el ave
data class Bird(
    val id: Int,
    val scientificName: String,
    val commonName: String,
    val imageName: String
)

// Estado de avistamiento con persistencia simple
data class Sighting(
    val observer: String = "",
    val count: Int = 0
) : java.io.Serializable

class MainActivity : ComponentActivity() {
    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                Scaffold(
                    topBar = {
                        CenterAlignedTopAppBar(
                            title = { Text("Aves de Los Olivos (81)") }
                        )
                    },
                    modifier = Modifier.fillMaxSize()
                ) { innerPadding ->
                    BirdCatalogApp(Modifier.padding(innerPadding))
                }
            }
        }
    }
}

@Composable
fun BirdCatalogApp(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val birds = remember { getBirdList() }
    
    // Cargamos los datos guardados al iniciar la app
    var sightings by remember { mutableStateOf(loadSightings(context)) }

    // Guardar automáticamente cada vez que los datos cambien
    LaunchedEffect(sightings) {
        saveSightings(context, sightings)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        items(birds, key = { it.id }) { bird ->
            val sighting = sightings[bird.id] ?: Sighting()
            BirdCard(
                bird = bird,
                sighting = sighting,
                onSightingChange = { newSighting ->
                    sightings = sightings + (bird.id to newSighting)
                }
            )
        }
    }
}

@Composable
fun BirdCard(
    bird: Bird,
    sighting: Sighting,
    onSightingChange: (Sighting) -> Unit
) {
    val context = LocalContext.current
    val imageResId = remember(bird.imageName) {
        context.resources.getIdentifier(bird.imageName, "drawable", context.packageName)
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column {
            if (imageResId != 0) {
                Image(
                    painter = painterResource(id = imageResId),
                    contentDescription = bird.commonName,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp),
                    contentScale = ContentScale.Crop
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Imagen no encontrada")
                }
            }
            
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = bird.commonName,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = bird.scientificName,
                    fontSize = 14.sp,
                    fontStyle = FontStyle.Italic,
                    color = MaterialTheme.colorScheme.secondary
                )
                
                Spacer(modifier = Modifier.height(12.dp))
                
                OutlinedTextField(
                    value = sighting.observer,
                    onValueChange = { onSightingChange(sighting.copy(observer = it)) },
                    label = { Text("Nombre de usuario / Notas") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                
                Spacer(modifier = Modifier.height(8.dp))
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Avistamientos: ${sighting.count}",
                        fontWeight = FontWeight.Bold
                    )
                    Row {
                        FilledTonalIconButton(
                            onClick = { if (sighting.count > 0) onSightingChange(sighting.copy(count = sighting.count - 1)) }
                        ) {
                            Text("-", fontSize = 24.sp)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        FilledIconButton(
                            onClick = { onSightingChange(sighting.copy(count = sighting.count + 1)) }
                        ) {
                            Text("+", fontSize = 24.sp)
                        }
                    }
                }
            }
        }
    }
}

// FUNCIONES DE PERSISTENCIA (Para que no se borre al cerrar la app)

fun saveSightings(context: Context, sightings: Map<Int, Sighting>) {
    val prefs = context.getSharedPreferences("bird_catalog_prefs", Context.MODE_PRIVATE)
    val json = JSONObject()
    try {
        sightings.forEach { (id, sighting) ->
            val birdData = JSONObject()
            birdData.put("observer", sighting.observer)
            birdData.put("count", sighting.count)
            json.put(id.toString(), birdData)
        }
        prefs.edit().putString("all_sightings", json.toString()).apply()
    } catch (e: Exception) {
        e.printStackTrace()
    }
}

fun loadSightings(context: Context): Map<Int, Sighting> {
    val prefs = context.getSharedPreferences("bird_catalog_prefs", Context.MODE_PRIVATE)
    val jsonString = prefs.getString("all_sightings", null) ?: return emptyMap()
    val result = mutableMapOf<Int, Sighting>()
    try {
        val json = JSONObject(jsonString)
        json.keys().forEach { key ->
            val id = key.toInt()
            val data = json.getJSONObject(key)
            result[id] = Sighting(
                observer = data.getString("observer"),
                count = data.getInt("count")
            )
        }
    } catch (e: Exception) {
        e.printStackTrace()
    }
    return result
}

fun getBirdList(): List<Bird> {
    val birdNames = listOf(
        "tiaris_olivaceus", "parkesia_noveboracensis", "vireo_chivi", "myiozetetes_similis",
        "elaenia_chiriquensis", "thamnophilus_multistriatus", "colibri_coruscans", "setophaga_castanea",
        "spinus_psaltria", "tyrannus_dominicensis", "sayornis_nigricans", "megaceryle_torquata",
        "tringa_solitaria", "sporophila_intermedia", "setophaga_aestiva", "gampsonyx_swainsonii",
        "ardea_alba", "phimosus_infuscatus", "saltator_olivascens", "molothrus_bonariensis",
        "pygochelidon_cyanoleuca", "progne_chalybea", "legatus_leucophaius", "myiozetetes_cayanensis",
        "zimmerius_chrysops", "tyrannulus_elatus", "thraupis_palmarum", "nemosia_pileata",
        "butorides_striata", "ortalis_ruficauda", "dendrocygna_autumnalis", "saltator_striatipectus",
        "sporophila_nigricollis", "volatinia_jacarina", "setophaga_pitiayumi", "hylophilus_flavipes",
        "tolmomyias_flaviventris", "pachyramphus_polychopterus", "formicivora_intermedia", "thamnophilus_doliatus",
        "ara_severus", "coereba_flaveola", "troglodytes_musculus", "myiodynastes_maculatus",
        "elaenia_flavogaster", "todirostrum_cinereum", "dendroplex_picus", "amazona_ochrocephala",
        "picumnus_squamulatus", "hypnelus_ruficollis", "rupornis_magnirostris", "amazilia_tzacatl",
        "piaya_cayana", "columbina_passerina", "machetornis_rixosa", "ardea_ibis",
        "sicalis_flaveola", "thraupis_episcopus", "gymnomystax_mexicanus", "icterus_nigrogularis",
        "euphonia_laniirostris", "mimus_gilvus", "polioptila_plumbea", "stelgidopteryx_ruficollis",
        "tyrannus_melancholicus", "megarynchus_pitangua", "pitangus_sulphuratus", "pyrocephalus_rubinus",
        "eupsittula_pertinax", "forpus_conspicillatus", "brotogeris_jugularis", "daptrius_chimachima",
        "caracara_plancus", "dryocopus_lineatus", "melanerpes_rubricapillus", "galbula_ruficauda",
        "syrigma_sibilatrix", "vanellus_chilensis", "columbina_squammata", "columbina_talpacoti",
        "columba_livia"
    )

    val commonNamesSpanish = mapOf(
        "tiaris_olivaceus" to "Semillerito Cariamarillo",
        "parkesia_noveboracensis" to "Reinita Acuática Norteña",
        "vireo_chivi" to "Víreo Chiví",
        "myiozetetes_similis" to "Mosquetero social",
        "elaenia_chiriquensis" to "Elenia Menor",
        "thamnophilus_multistriatus" to "Pavita Hormiguera Coronipintada",
        "colibri_coruscans" to "Orejivioleta Ventriazul",
        "setophaga_castanea" to "Reinita Pechicastaña",
        "spinus_psaltria" to "Jilguero Menor",
        "tyrannus_dominicensis" to "Tirano Gris",
        "sayornis_nigricans" to "Febe Guardarrios",
        "megaceryle_torquata" to "Martín Pescador Grande",
        "tringa_solitaria" to "Andarríos Solitario",
        "sporophila_intermedia" to "Espiguero Gris",
        "setophaga_aestiva" to "Reinita Amarilla Américana",
        "gampsonyx_swainsonii" to "Elanio Perla",
        "ardea_alba" to "Garceta Grande (Blanca)",
        "phimosus_infuscatus" to "Ibis Caripelado",
        "saltator_olivascens" to "Pepitero Oliváceo",
        "molothrus_bonariensis" to "Vaquero Brilloso",
        "pygochelidon_cyanoleuca" to "Golondrina Azuliblanca",
        "progne_chalybea" to "Martín Pechigrís",
        "legatus_leucophaius" to "Mosquero Pirata",
        "myiozetetes_cayanensis" to "Mosquero Alicastaño",
        "zimmerius_chrysops" to "Tiranolete Caridorado",
        "tyrannulus_elatus" to "Tiranolete Coroniamarillo",
        "thraupis_palmarum" to "Tangara Palmera",
        "nemosia_pileata" to "Tangara Encapuchada",
        "butorides_striata" to "Garcilla Estriada",
        "ortalis_ruficauda" to "Guacharaca",
        "dendrocygna_autumnalis" to "Pato Silbador",
        "saltator_striatipectus" to "Saltador Listado",
        "sporophila_nigricollis" to "Espiguero Ventriamarillo",
        "volatinia_jacarina" to "Semillerito Negriazulado",
        "setophaga_pitiayumi" to "Parula Tropical",
        "hylophilus_flavipes" to "Verderón Patipálido",
        "tolmomyias_flaviventris" to "Picoancho Loriocráceo",
        "pachyramphus_polychopterus" to "Cabezón Aliblanco",
        "formicivora_intermedia" to "Coicorita del Norte",
        "thamnophilus_doliatus" to "Batará Barreteado",
        "ara_severus" to "Guacamayo Frenticastaño",
        "coereba_flaveola" to "Mielero Flavo",
        "troglodytes_musculus" to "Soterrey Criollo",
        "myiodynastes_maculatus" to "Mosquero Rayado",
        "elaenia_flavogaster" to "Elaenia Penachuda",
        "todirostrum_cinereum" to "Espatulilla Común",
        "dendroplex_picus" to "Trepatroncos Piquirecto",
        "amazona_ochrocephala" to "Amazona Coroniamarilla",
        "picumnus_squamulatus" to "Telegrafista Escamado",
        "hypnelus_ruficollis" to "Aguantapiedras Gargantirufo",
        "rupornis_magnirostris" to "Gavilán Campestre (Caminero)",
        "amazilia_tzacatl" to "Amazilia Colirrufa",
        "piaya_cayana" to "Cuco Ardilla",
        "columbina_passerina" to "Tortolita Común",
        "machetornis_rixosa" to "Tirano Picabuey",
        "ardea_ibis" to "Garceta Bueyera",
        "sicalis_flaveola" to "Canario Azafranado",
        "thraupis_episcopus" to "Tangara Azuleja",
        "gymnomystax_mexicanus" to "Negro Bolsero",
        "icterus_nigrogularis" to "Gonzalito",
        "euphonia_laniirostris" to "Eufonia Piquigruesa",
        "mimus_gilvus" to "Sinsonte Tropical",
        "polioptila_plumbea" to "Perlita Tropical",
        "stelgidopteryx_ruficollis" to "Golondrina Alirasposa Sureña",
        "tyrannus_melancholicus" to "Tirano Tropical",
        "megarynchus_pitangua" to "Mosquero Picudo",
        "pitangus_sulphuratus" to "Bienteveo Grande",
        "pyrocephalus_rubinus" to "Mosquero Bermellón",
        "eupsittula_pertinax" to "Perico Cara Sucia",
        "forpus_conspicillatus" to "Periquito Ojiazul",
        "brotogeris_jugularis" to "Churica",
        "daptrius_chimachima" to "Caracara Bayo",
        "caracara_plancus" to "Caracara Crestado",
        "dryocopus_lineatus" to "Carpintero Lineado",
        "melanerpes_rubricapillus" to "Carpintero Habado",
        "galbula_ruficauda" to "Jacamar Colirrufo",
        "syrigma_sibilatrix" to "Garza Silbadora",
        "vanellus_chilensis" to "Alcaraván",
        "columbina_squammata" to "Tortolita Escamada",
        "columbina_talpacoti" to "Tortolita Colorada",
        "columba_livia" to "Paloma Doméstica"
    )

    return birdNames.mapIndexed { index, name ->
        val scientific = name.replace("_", " ").replaceFirstChar { it.uppercase() }
        Bird(
            id = index + 1,
            scientificName = scientific,
            commonName = commonNamesSpanish[name] ?: scientific,
            imageName = "ave_${index + 1}_$name"
        )
    }
}
