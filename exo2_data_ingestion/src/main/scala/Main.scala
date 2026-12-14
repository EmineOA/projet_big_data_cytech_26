import org.apache.spark.sql.{DataFrame, SparkSession}

/** Job Spark de l'exercice 2 (nettoyage et ingestion), écrit ticket par ticket. */
object Main {
  def main(args: Array[String]): Unit = {
    val mois = if (args.nonEmpty && !args(0).startsWith("--")) args(0) else "2024-01"
    val fichier = s"yellow_tripdata_$mois.parquet"

    val spark = creerSession()
    println(s"Spark ${spark.version}, mois traité : $mois")

    // Règle 2.4 d'abord : un fichier sans les colonnes du contrat arrête le job
    val brut = Contrat.verifierColonnes(lireBrut(spark, Config.RawBucket + fichier))

    spark.stop()
  }

  /** Session Spark configurée pour lire et écrire dans RustFS par le connecteur S3A. */
  def creerSession(): SparkSession = {
    val spark = SparkSession.builder()
      .appName("Exo2")
      .master(Config.SparkMaster)
      .config("spark.hadoop.fs.s3a.access.key", Config.S3AccessKey)
      .config("spark.hadoop.fs.s3a.secret.key", Config.S3SecretKey)
      .config("spark.hadoop.fs.s3a.endpoint", Config.S3Endpoint)
      .config("spark.hadoop.fs.s3a.path.style.access", "true")
      .config("spark.hadoop.fs.s3a.connection.ssl.enabled", "false")
      .config("spark.hadoop.fs.s3a.fast.upload.buffer", "bytebuffer")
      .getOrCreate()
    spark.sparkContext.setLogLevel("WARN")
    spark
  }

  /** Lit le parquet brut et affiche son schéma et ses 5 premières lignes. */
  def lireBrut(spark: SparkSession, chemin: String): DataFrame = {
    val brut = spark.read.parquet(chemin)
    println(s"Fichier brut : $chemin")
    brut.printSchema()
    brut.show(5)
    brut
  }
}
