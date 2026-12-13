import org.apache.spark.sql.{Column, DataFrame}
import org.apache.spark.sql.functions._

/** Contrat de données des courses Yellow Taxi, d'après le
  * "Data Dictionary – Yellow Taxi Trip Records" de la NYC TLC.
  */
object Contrat {
  /** Colonne ajoutée par le contrôle : noms des colonnes qui ne respectent pas le contrat. */
  val Motifs = "motifs_rejet"

  /** Une règle par colonne : la condition qu'une ligne valide doit respecter. */
  def regles(mois: String): Seq[(String, Column)] = Seq(
    // 1 = Creative Mobile Technologies, 2 = Curb Mobility, 6 = Myle Technologies, 7 = Helix
    "VendorID" -> col("VendorID").isin(1, 2, 6, 7),
    // Le fichier d'un mois ne doit contenir que les courses de ce mois
    "tpep_pickup_datetime" -> (date_format(col("tpep_pickup_datetime"), "yyyy-MM") === mois),
    "tpep_dropoff_datetime" -> (col("tpep_dropoff_datetime") > col("tpep_pickup_datetime")),
    "passenger_count" -> (col("passenger_count") >= 1),
    "trip_distance" -> (col("trip_distance") > 0),
    // 1 Standard, 2 JFK, 3 Newark, 4 Nassau/Westchester, 5 Négocié, 6 Groupe, 99 Inconnu
    "RatecodeID" -> col("RatecodeID").isin(1, 2, 3, 4, 5, 6, 99),
    "store_and_fwd_flag" -> col("store_and_fwd_flag").isin("Y", "N"),
    // Zones TLC : 1 à 263, plus 264 (Unknown) et 265 (Outside of NYC)
    "PULocationID" -> col("PULocationID").between(1, 265),
    "DOLocationID" -> col("DOLocationID").between(1, 265),
    // 0 Flex Fare, 1 Carte, 2 Espèces, 3 Gratuit, 4 Litige, 5 Inconnu, 6 Annulé
    "payment_type" -> col("payment_type").isin(0, 1, 2, 3, 4, 5, 6),
    "fare_amount" -> (col("fare_amount") >= 0),
    "extra" -> (col("extra") >= 0),
    "mta_tax" -> col("mta_tax").isin(0.0, 0.5),
    "tip_amount" -> (col("tip_amount") >= 0),
    "tolls_amount" -> (col("tolls_amount") >= 0),
    // 0,30 $ jusqu'à fin 2022, 1,00 $ depuis
    "improvement_surcharge" -> col("improvement_surcharge").isin(0.0, 0.3, 1.0),
    "total_amount" -> (col("total_amount") >= 0),
    "congestion_surcharge" -> (col("congestion_surcharge") >= 0),
    // 1,25 $ jusqu'à 2022, 1,75 $ depuis (prises en charge à JFK et LaGuardia)
    "airport_fee" -> col("airport_fee").isin(0.0, 1.25, 1.75),
    // Colonne présente seulement à partir de janvier 2025
    "cbd_congestion_fee" -> (col("cbd_congestion_fee") >= 0)
  )

  /** Ajoute la colonne motifs_rejet (vide si la ligne respecte tout le contrat).
    * Une valeur nulle est considérée comme non conforme.
    */
  def controler(df: DataFrame, mois: String): DataFrame = {
    val presentes = regles(mois).filter { case (c, _) => df.columns.exists(_.equalsIgnoreCase(c)) }
    val motifs = presentes.map { case (c, ok) => when(!coalesce(ok, lit(false)), lit(c)) }
    df.withColumn(Motifs, array_compact(array(motifs: _*)))
  }
}
