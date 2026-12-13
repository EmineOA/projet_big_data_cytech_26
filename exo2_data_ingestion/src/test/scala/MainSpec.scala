import java.time.LocalDateTime
import org.apache.spark.sql.{DataFrame, SparkSession}
import org.apache.spark.sql.functions._
import org.scalatest.BeforeAndAfterAll
import org.scalatest.funsuite.AnyFunSuite

/** Une course telle qu'elle arrive dans les fichiers parquet de la TLC (mêmes noms de colonnes). */
case class Course(
  VendorID: Option[Int],
  tpep_pickup_datetime: Option[LocalDateTime],
  tpep_dropoff_datetime: Option[LocalDateTime],
  passenger_count: Option[Long],
  trip_distance: Option[Double],
  RatecodeID: Option[Long],
  store_and_fwd_flag: Option[String],
  PULocationID: Option[Int],
  DOLocationID: Option[Int],
  payment_type: Option[Long],
  fare_amount: Option[Double],
  extra: Option[Double],
  mta_tax: Option[Double],
  tip_amount: Option[Double],
  tolls_amount: Option[Double],
  improvement_surcharge: Option[Double],
  total_amount: Option[Double],
  congestion_surcharge: Option[Double],
  Airport_fee: Option[Double]
)

class MainSpec extends AnyFunSuite with BeforeAndAfterAll {
  lazy val spark: SparkSession = SparkSession.builder()
    .master("local[1]")
    .appName("MainSpec")
    .config("spark.ui.enabled", "false")
    .getOrCreate()

  import spark.implicits._

  override def afterAll(): Unit = spark.stop()

  val conforme: Course = Course(
    VendorID = Some(2),
    tpep_pickup_datetime = Some(LocalDateTime.of(2024, 1, 15, 8, 0, 0)),
    tpep_dropoff_datetime = Some(LocalDateTime.of(2024, 1, 15, 8, 20, 30)),
    passenger_count = Some(1L),
    trip_distance = Some(3.5),
    RatecodeID = Some(1L),
    store_and_fwd_flag = Some("N"),
    PULocationID = Some(161),
    DOLocationID = Some(237),
    payment_type = Some(1L),
    fare_amount = Some(18.4),
    extra = Some(1.0),
    mta_tax = Some(0.5),
    tip_amount = Some(4.0),
    tolls_amount = Some(0.0),
    improvement_surcharge = Some(1.0),
    total_amount = Some(27.4),
    congestion_surcharge = Some(2.5),
    Airport_fee = Some(0.0)
  )

  def df(courses: Course*): DataFrame = courses.toDF()

  def motifs(data: DataFrame): Seq[String] =
    Contrat.controler(data, "2024-01").select(Contrat.Motifs).as[Seq[String]].head()

  test("une course conforme au contrat n'a aucun motif de rejet") {
    assert(motifs(df(conforme)).isEmpty)
  }

  // (colonne attendue dans les motifs, valeur testée, course modifiée)
  Seq(
    ("VendorID", "3", conforme.copy(VendorID = Some(3))),
    ("tpep_pickup_datetime", "décembre 2023", conforme.copy(tpep_pickup_datetime = Some(LocalDateTime.of(2023, 12, 31, 23, 50)))),
    ("tpep_dropoff_datetime", "avant la prise en charge", conforme.copy(tpep_dropoff_datetime = Some(LocalDateTime.of(2024, 1, 15, 7, 59)))),
    ("passenger_count", "0", conforme.copy(passenger_count = Some(0L))),
    ("passenger_count", "nul", conforme.copy(passenger_count = None)),
    ("trip_distance", "0", conforme.copy(trip_distance = Some(0.0))),
    ("RatecodeID", "7", conforme.copy(RatecodeID = Some(7L))),
    ("store_and_fwd_flag", "X", conforme.copy(store_and_fwd_flag = Some("X"))),
    ("PULocationID", "266", conforme.copy(PULocationID = Some(266))),
    ("DOLocationID", "0", conforme.copy(DOLocationID = Some(0))),
    ("payment_type", "7", conforme.copy(payment_type = Some(7L))),
    ("fare_amount", "-18.4", conforme.copy(fare_amount = Some(-18.4))),
    ("extra", "-1", conforme.copy(extra = Some(-1.0))),
    ("mta_tax", "-0.5", conforme.copy(mta_tax = Some(-0.5))),
    ("tip_amount", "-4", conforme.copy(tip_amount = Some(-4.0))),
    ("tolls_amount", "-6.94", conforme.copy(tolls_amount = Some(-6.94))),
    ("improvement_surcharge", "0.5", conforme.copy(improvement_surcharge = Some(0.5))),
    ("total_amount", "-27.4", conforme.copy(total_amount = Some(-27.4))),
    ("congestion_surcharge", "-2.5", conforme.copy(congestion_surcharge = Some(-2.5))),
    ("airport_fee", "nul", conforme.copy(Airport_fee = None))
  ).foreach { case (colonne, valeur, course) =>
    test(s"$colonne = $valeur est rejetée") {
      assert(motifs(df(course)) == Seq(colonne))
    }
  }

  test("tous les motifs d'une même course sont conservés") {
    val course = conforme.copy(VendorID = None, trip_distance = Some(-1.0), payment_type = Some(9L))
    assert(motifs(df(course)) == Seq("VendorID", "trip_distance", "payment_type"))
  }

  test("la règle cbd_congestion_fee ne s'applique qu'aux fichiers qui ont la colonne") {
    assert(motifs(df(conforme).withColumn("cbd_congestion_fee", lit(-0.75))) == Seq("cbd_congestion_fee"))
    assert(motifs(df(conforme).withColumn("cbd_congestion_fee", lit(0.75))).isEmpty)
  }

  test("versModele produit exactement les colonnes de fait_course") {
    val colonnes = Seq(
      "vendor_id", "date_id", "pu_location_id", "do_location_id", "rate_code_id", "payment_type_id",
      "pickup_datetime", "dropoff_datetime", "store_and_fwd", "passenger_count", "trip_distance",
      "duree_minutes", "fare_amount", "extra", "mta_tax", "tip_amount", "tolls_amount",
      "improvement_surcharge", "congestion_surcharge", "airport_fee", "cbd_congestion_fee", "total_amount"
    )
    assert(Entrepot.versModele(df(conforme)).columns.toSeq == colonnes)
  }

  test("versModele calcule la clé de date, la durée et le flag store_and_fwd") {
    val ligne = Entrepot.versModele(df(conforme.copy(store_and_fwd_flag = Some("Y")))).head()
    assert(ligne.getAs[Int]("date_id") == 20240115)
    assert(ligne.getAs[java.math.BigDecimal]("duree_minutes") == new java.math.BigDecimal("20.50"))
    assert(ligne.getAs[Boolean]("store_and_fwd"))
    assert(ligne.getAs[java.math.BigDecimal]("cbd_congestion_fee") == new java.math.BigDecimal("0.00"))
    assert(ligne.getAs[java.math.BigDecimal]("total_amount") == new java.math.BigDecimal("27.40"))
  }

  test("bornesDuMois donne le premier et le dernier date_id possibles du mois") {
    assert(Entrepot.bornesDuMois("2024-01") == (20240101, 20240131))
    assert(Entrepot.bornesDuMois("2024-12") == (20241201, 20241231))
  }
}
