import org.apache.spark.sql.DataFrame
import org.apache.spark.sql.functions._

/** Branche 2 : chargement des courses conformes dans le Data Warehouse
  * (tables créées par exo3_sql_olap/creation.sql). Le job remplit dim_date puis fait_course ;
  * les autres dimensions viennent de exo3_sql_olap/insertion.sql.
  */
object Entrepot {
  /** Dimension temps : une ligne par jour où commence au moins une course,
    * avec les colonnes de dim_date. jour_semaine vaut 1 le lundi et 7 le dimanche.
    */
  def dimDate(courses: DataFrame): DataFrame = {
    val jour = col("date_complete")
    val jourSemaine = expr("weekday(date_complete)") + 1 // weekday : 0 = lundi
    courses
      .select(to_date(col("tpep_pickup_datetime")).as("date_complete"))
      .distinct()
      .select(
        date_format(jour, "yyyyMMdd").cast("int").as("date_id"),
        jour,
        year(jour).cast("smallint").as("annee"),
        quarter(jour).cast("smallint").as("trimestre"),
        month(jour).cast("smallint").as("mois"),
        dayofmonth(jour).cast("smallint").as("jour"),
        jourSemaine.cast("smallint").as("jour_semaine"),
        (jourSemaine >= 6).as("est_weekend")
      )
  }
}
