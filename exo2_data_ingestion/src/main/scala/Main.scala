import java.net.URI
import org.apache.spark.sql.{DataFrame, SparkSession}
import org.apache.spark.sql.functions._
import software.amazon.awssdk.auth.credentials.{AwsBasicCredentials, StaticCredentialsProvider}
import software.amazon.awssdk.http.apache.ApacheHttpClient
import software.amazon.awssdk.regions.Region
import software.amazon.awssdk.services.s3.S3Client
import software.amazon.awssdk.services.s3.model.{CreateBucketRequest, HeadBucketRequest, NoSuchBucketException}

/** Job Spark unique à deux branches :
  *  - branche 1 : courses conformes au contrat, en parquet dans RustFS (pour le ML) ;
  *  - branche 2 : mêmes courses transformées en mémoire puis chargées dans PostgreSQL.
  */
object Main {
  def main(args: Array[String]): Unit = {
    val mois = if (args.nonEmpty && !args(0).startsWith("--")) args(0) else "2024-01"
    val fichier = s"yellow_tripdata_$mois.parquet"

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

    val brut = spark.read.parquet(Config.RawBucket + fichier)
    val controle = Contrat.controler(brut, mois)
    afficherRejets(brut, controle)

    // Gardées en mémoire : les deux branches partent des mêmes données sans relire RustFS
    val conformes = controle.filter(size(col(Contrat.Motifs)) === 0).drop(Contrat.Motifs).cache()
    brancheUn(spark, conformes, fichier)
    brancheDeux(conformes, mois)

    conformes.unpersist()
    spark.stop()
  }

  private def afficherRejets(brut: DataFrame, controle: DataFrame): Unit = {
    println(s"Lignes lues : ${brut.count()}")
    println("Lignes non conformes par colonne (une ligne peut enfreindre plusieurs règles) :")
    controle.select(explode(col(Contrat.Motifs)).as("colonne"))
      .groupBy("colonne").count()
      .orderBy(desc("count"))
      .show(30, truncate = false)
  }

  /** Branche 1 : validation selon le contrat NYC TLC, résultat en parquet dans RustFS. */
  def brancheUn(spark: SparkSession, conformes: DataFrame, fichier: String): Unit = {
    val destination = Config.CleanBucket + fichier
    creerBucketSiAbsent(Config.CleanBucket)
    conformes.write.mode("overwrite").parquet(destination)

    // Vérification : Spark relit le résultat depuis RustFS
    val n = spark.read.parquet(destination).count()
    println(s"Branche 1 OK : $destination contient $n courses conformes")
  }

  /** Crée le bucket de destination s'il n'existe pas (Spark ne crée pas les buckets),
    * pour que le job puisse être lancé sans demo.sh.
    */
  private def creerBucketSiAbsent(bucket: String): Unit = {
    val nom = new URI(bucket).getHost
    val s3 = S3Client.builder()
      .endpointOverride(new URI(Config.S3Endpoint.stripSuffix("/")))
      .region(Region.US_EAST_1)
      .forcePathStyle(true)
      .credentialsProvider(StaticCredentialsProvider.create(
        AwsBasicCredentials.create(Config.S3AccessKey, Config.S3SecretKey)))
      .httpClientBuilder(ApacheHttpClient.builder())
      .build()
    try {
      try s3.headBucket(HeadBucketRequest.builder().bucket(nom).build())
      catch {
        case _: NoSuchBucketException =>
          s3.createBucket(CreateBucketRequest.builder().bucket(nom).build())
          println(s"Bucket $nom absent : créé")
      }
    } finally s3.close()
  }

  /** Branche 2 : transformation au format du Data Warehouse et chargement dans PostgreSQL. */
  def brancheDeux(conformes: DataFrame, mois: String): Unit = {
    Entrepot.charger(Entrepot.versModele(conformes), mois)
    println(s"Branche 2 OK : ${Entrepot.TableFaits} contient ${Entrepot.compter(mois)} courses pour $mois")
  }
}
