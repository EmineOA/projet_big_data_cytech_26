import org.apache.spark.sql.{Column, DataFrame}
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

  private def montant(c: String): Column = col(c).cast("decimal(10,2)").as(c)

  /** Transforme les courses conformes au format de la table fait_course. */
  def versModele(conformes: DataFrame): DataFrame = {
    val cbd =
      if (conformes.columns.exists(_.equalsIgnoreCase("cbd_congestion_fee"))) montant("cbd_congestion_fee")
      else lit(0).cast("decimal(10,2)").as("cbd_congestion_fee")
    val dureeSecondes = expr("timestampdiff(SECOND, tpep_pickup_datetime, tpep_dropoff_datetime)")

    conformes.select(
      col("VendorID").cast("smallint").as("vendor_id"),
      date_format(col("tpep_pickup_datetime"), "yyyyMMdd").cast("int").as("date_id"),
      col("PULocationID").cast("smallint").as("pu_location_id"),
      col("DOLocationID").cast("smallint").as("do_location_id"),
      col("RatecodeID").cast("smallint").as("rate_code_id"),
      col("payment_type").cast("smallint").as("payment_type_id"),
      col("tpep_pickup_datetime").as("pickup_datetime"),
      col("tpep_dropoff_datetime").as("dropoff_datetime"),
      (col("store_and_fwd_flag") === "Y").as("store_and_fwd"),
      col("passenger_count").cast("smallint").as("passenger_count"),
      montant("trip_distance"),
      (dureeSecondes / 60).cast("decimal(10,2)").as("duree_minutes"),
      montant("fare_amount"),
      montant("extra"),
      montant("mta_tax"),
      montant("tip_amount"),
      montant("tolls_amount"),
      montant("improvement_surcharge"),
      montant("congestion_surcharge"),
      montant("airport_fee"),
      cbd,
      montant("total_amount")
    )
  }
}
