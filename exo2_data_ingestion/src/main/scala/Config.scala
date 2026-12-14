/** Paramètres du job, surchargeables par variables d'environnement lors du déploiement.
  * Les valeurs par défaut correspondent au docker-compose lancé en local.
  */
object Config {
  private def env(nom: String, defaut: String): String = sys.env.getOrElse(nom, defaut)

  val SparkMaster: String = env("SPARK_MASTER", "local[*]")

  val S3Endpoint: String = env("S3_ENDPOINT", "http://localhost:9000/")
  val S3AccessKey: String = env("S3_ACCESS_KEY", "rustfsadmin")
  val S3SecretKey: String = env("S3_SECRET_KEY", "rustfsadmin")
  val RawBucket: String = env("RAW_BUCKET", "s3a://nyc-raw/")
  val CleanBucket: String = env("CLEAN_BUCKET", "s3a://nyc-clean/")
}
