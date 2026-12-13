import java.sql.{DriverManager, PreparedStatement}
import org.apache.spark.sql.{Column, DataFrame}
import org.apache.spark.sql.functions._

/** Branche 2 : chargement des courses conformes dans la table de faits du Data Warehouse
  * (tables créées par exo3_sql_olap/creation.sql).
  */
object Entrepot {
  val TableFaits = "fait_course"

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

  /** Charge les courses d'un mois dans fait_course. Les courses de ce mois déjà présentes
    * sont d'abord supprimées : relancer le job pour un mois ne crée pas de doublons.
    */
  def charger(modele: DataFrame, mois: String): Unit = {
    // Échoue aussi si la table n'existe pas, ce qui évite que Spark la crée sans contraintes
    val supprimees = requeteSurLeMois(s"DELETE FROM $TableFaits WHERE date_id BETWEEN ? AND ?", mois)(_.executeUpdate())
    println(s"Courses de $mois déjà présentes et supprimées : $supprimees")

    modele.write
      .mode("append")
      .format("jdbc")
      .option("url", Config.JdbcUrl)
      .option("user", Config.JdbcUser)
      .option("password", Config.JdbcPassword)
      .option("driver", "org.postgresql.Driver")
      .option("dbtable", TableFaits)
      .option("batchsize", "10000")
      .save()
  }

  /** Nombre de courses d'un mois présentes dans fait_course. */
  def compter(mois: String): Long =
    requeteSurLeMois(s"SELECT count(*) FROM $TableFaits WHERE date_id BETWEEN ? AND ?", mois) { st =>
      val rs = st.executeQuery()
      rs.next()
      rs.getLong(1)
    }

  /** "2024-01" donne (20240101, 20240131) au format de dim_date.date_id. */
  def bornesDuMois(mois: String): (Int, Int) = {
    val base = mois.replace("-", "").toInt * 100
    (base + 1, base + 31)
  }

  /** Exécute une requête dont les deux paramètres sont les bornes du mois. */
  private def requeteSurLeMois[T](sql: String, mois: String)(f: PreparedStatement => T): T = {
    val (debut, fin) = bornesDuMois(mois)
    val conn = DriverManager.getConnection(Config.JdbcUrl, Config.JdbcUser, Config.JdbcPassword)
    try {
      val st = conn.prepareStatement(sql)
      st.setInt(1, debut)
      st.setInt(2, fin)
      f(st)
    } finally conn.close()
  }
}
