import java.io.InputStreamReader
import java.nio.charset.StandardCharsets
import java.util.Properties

/** Paramètres du job : adresses, identifiants et noms de bucket.
  * Chacun est lu dans la variable d'environnement de même nom, sinon dans
  * src/main/resources/application.properties (valeurs du docker-compose local).
  * Le code Scala ne contient ni adresse ni mot de passe.
  */
object Config {
  private val Fichier = "/application.properties"

  private val proprietes: Properties = {
    val p = new Properties()
    val in = getClass.getResourceAsStream(Fichier)
    if (in != null) {
      try p.load(new InputStreamReader(in, StandardCharsets.UTF_8))
      finally in.close()
    }
    p
  }

  /** Valeur du paramètre : variable d'environnement d'abord, puis application.properties. */
  private def param(nom: String): String =
    sys.env.get(nom)
      .orElse(Option(proprietes.getProperty(nom)))
      .getOrElse(throw new IllegalStateException(
        s"Paramètre $nom introuvable : définir la variable d'environnement $nom ou l'ajouter à $Fichier"))

  val SparkMaster: String = param("SPARK_MASTER")

  val S3Endpoint: String = param("S3_ENDPOINT")
  val S3AccessKey: String = param("S3_ACCESS_KEY")
  val S3SecretKey: String = param("S3_SECRET_KEY")
  val RawBucket: String = param("RAW_BUCKET")
  val CleanBucket: String = param("CLEAN_BUCKET")

  val JdbcUrl: String = param("JDBC_URL")
  val JdbcUser: String = param("JDBC_USER")
  val JdbcPassword: String = param("JDBC_PASSWORD")
}
