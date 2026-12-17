import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.URL
import java.net.URLEncoder


class FacebookAuthorization {

    fun convertShortLivingTokenToLongLivingOne(): String {

        val facebook4jProperties: Facebook4jProperties = Facebook4jProperties()

        val url = "https://graph.facebook.com/oauth/access_token"
        val charset = "UTF-8"
        val grandType = "fb_exchange_token"

        val query = java.lang.String.format(
            "grant_type=%s&client_id=%s&client_secret=%s&fb_exchange_token=%s",
            URLEncoder.encode(grandType, charset),

            URLEncoder.encode(facebook4jProperties.getProperty("oauth.appId"), charset),
            URLEncoder.encode(facebook4jProperties.getProperty("oauth.appSecret"), charset),
            URLEncoder.encode(facebook4jProperties.getProperty("oauth.accessToken"), charset)
        )
        val ins = URL("$url?$query").openConnection().inputStream
        val isr = InputStreamReader(ins)
        val `in` = BufferedReader(isr)

        var inputLine: String
        var result = ""
        while (`in`.readLine().also { inputLine = it } != null) {
            println(inputLine)
            result += inputLine
        }
        `in`.close()

        val params = result.split("&".toRegex()).dropLastWhile { it.isEmpty() }.toTypedArray()
        val map: MutableMap<String, String> = HashMap()
        for (param in params) {
            val name = param.split("=".toRegex()).dropLastWhile { it.isEmpty() }.toTypedArray()[0]
            val value = param.split("=".toRegex()).dropLastWhile { it.isEmpty() }.toTypedArray()[1]
            map[name] = value
        }
        val longToken = map["access_token"]

        return ""
    }
}