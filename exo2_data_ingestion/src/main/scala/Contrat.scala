import org.apache.spark.sql.DataFrame
import org.apache.spark.sql.types._

/** Contrat de données des courses Yellow Taxi, d'après le
  * "Data Dictionary – Yellow Taxi Trip Records" de la NYC TLC.
  * Le détail colonne par colonne est dans docs/contrat-donnees.md.
  */
object Contrat {
  // Familles de types : le type exact d'une colonne change selon les années
  // (passenger_count est un entier en 2024, un décimal en 2023), on vérifie donc la famille.
  val Nombre = "nombre"
  val Horodatage = "horodatage"
  val Texte = "texte"

  /** Colonnes du contrat et famille de type attendue. */
  val Colonnes: Seq[(String, String)] = Seq(
    "VendorID" -> Nombre,
    "tpep_pickup_datetime" -> Horodatage,
    "tpep_dropoff_datetime" -> Horodatage,
    "passenger_count" -> Nombre,
    "trip_distance" -> Nombre,
    "RatecodeID" -> Nombre,
    "store_and_fwd_flag" -> Texte,
    "PULocationID" -> Nombre,
    "DOLocationID" -> Nombre,
    "payment_type" -> Nombre,
    "fare_amount" -> Nombre,
    "extra" -> Nombre,
    "mta_tax" -> Nombre,
    "tip_amount" -> Nombre,
    "tolls_amount" -> Nombre,
    "improvement_surcharge" -> Nombre,
    "total_amount" -> Nombre,
    "congestion_surcharge" -> Nombre,
    "airport_fee" -> Nombre,
    "cbd_congestion_fee" -> Nombre
  )

  /** Colonnes qui n'existent pas dans tous les fichiers : cbd_congestion_fee depuis janvier 2025. */
  val Facultatives: Set[String] = Set("cbd_congestion_fee")

  /** Règle 2.4 : colonnes et types. Rend le DataFrame tel quel s'il a toutes les colonnes
    * du contrat avec la bonne famille de type, sinon échoue en les listant.
    * Les noms sont comparés sans tenir compte de la casse (le fichier dit Airport_fee).
    */
  def verifierColonnes(df: DataFrame): DataFrame = {
    val types = df.schema.fields.map(f => f.name.toLowerCase -> f.dataType).toMap
    val erreurs = Colonnes.flatMap { case (colonne, attendue) =>
      types.get(colonne.toLowerCase) match {
        case None if Facultatives(colonne) => None
        case None => Some(s"$colonne : colonne absente")
        case Some(t) if famille(t) != attendue => Some(s"$colonne : type ${t.simpleString}, attendu : $attendue")
        case _ => None
      }
    }
    if (erreurs.nonEmpty) {
      throw new IllegalArgumentException(
        erreurs.mkString("Le fichier ne respecte pas le contrat de données :\n  ", "\n  ", ""))
    }
    df
  }

  private def famille(t: DataType): String = t match {
    case _: NumericType => Nombre
    case _: TimestampType | _: TimestampNTZType => Horodatage
    case _: StringType => Texte
    case autre => autre.simpleString
  }
}
