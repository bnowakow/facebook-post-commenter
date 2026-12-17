import com.restfb.Connection
import com.restfb.FacebookClient
import com.restfb.types.Post
import mu.KLogger
import java.io.BufferedReader
import java.io.File
import java.io.FileOutputStream
import java.io.FileReader
import java.io.OutputStream
import kotlin.math.min

class FpPostsProcessor (private val logger: KLogger,
                        private val facebookProperties: FacebookProperties,
                        private val facebook4jProperties: Facebook4jProperties,
                        private val facebookReplies: FacebookReplies,
                        private val restfbClient: FacebookClient,
                        var facebookSharedPosts: FacebookSharedPosts?) {

    var postIds: MutableList<String> = ArrayList()

    private fun fetchAllPostsFromFanpage(fanpageId: String): ArrayList<Post> {

        val file = File(System.getProperty("user.dir") + "/src/main/resources/fpPosts.txt")

        if (facebook4jProperties.getProperty("enabled") == "true") {

            var postConnection: Connection<Post> = restfbClient.fetchConnection(
                "$fanpageId/feed", Post::class.java,
            )

            val allPosts: ArrayList<Post> = ArrayList()
            while (true) {
                for (postList in postConnection) {
                    allPosts.addAll(postList)
                    for (post in postList) {
                        val postId = post.id
                        // TODO extract to separate method since it's copied from FbacebookSharedPosts
                        // write id's of fanpage posts to resource file to have it as backup when we'll again problem with obtaining fb api token
                        if (!BufferedReader(FileReader(file)).lines().toList()
                                .contains(post.id)
                        ) {
                            // ad post list doesn't contain post id
                            logger.info("\t\t\tfanpage post is not in our list, trying to add: " + post.id.toString())
                            val output: OutputStream = FileOutputStream(file, true)
                            output.write((post.id + System.lineSeparator()).toByteArray())
                            output.close()
                        } else {
                            logger.debug("\t\t\tfanpage post is already on our list: " + post.id.toString())
                        }
                    }
                }
                if (postConnection.nextPageUrl != null) {
                    postConnection = restfbClient.fetchConnectionPage(postConnection.nextPageUrl, Post::class.java)
                } else {
                    break
                }
            }

            return allPosts
        } else {
            // read previously saved cached id's of fanpage posts
            var arrayList = arrayListOf<Post>()
            for (postId in BufferedReader(FileReader(file)).lines().toList()) {
                val post: Post = Post()
                post.id = postId
                arrayList.add(post)
            }
            return arrayList
        }
    }

    fun processFpPost() {
        /************************
         * Fanpage Posts
         ***********************/

        val posts: ArrayList<Post> = fetchAllPostsFromFanpage(facebook4jProperties.getProperty("fanpage.id"))
        logger.info("will be processing ${posts.size} fan page posts:")

        if (facebookProperties.getProperty("developer-mode-enabled") == "true") {
            logger.info("developer-mode is enabled will process subset of all posts")
        }
        var fpPostsCounter = 1
        for (post in posts) {

            postIds.add(post.id)

            if (facebookProperties.getProperty("developer-mode-enabled") == "true") {
                if (fpPostsCounter > 3) {
//                if (fpPostsCounter < 2 || fpPostsCounter > 4) { // only for posts from 2 to 4
//                if (fpPostsCounter != 4) {
//                if (true) { // no posts
                    fpPostsCounter++
                    continue
                }
            }
            logger.info("in ${fpPostsCounter}/${posts.size} post [${post.message?.substring(0, min(post.message.length, 30))}...], ${post.id}")

            // comments under posts via API
            // TODO this will fail with property absent in file
            if (facebook4jProperties.getProperty("enabled") == "true") {
                if (facebook4jProperties.getProperty("api-commenting-enabled") == "true") {
                    logger.info("\tlooking into comments under fanpage post with API")
                    facebookReplies.checkIfAllCommentsUnderPostContainAdminComment(post.id)
                }
            }

            // shared posts via API
            //  val sharedPosts = facebook.getSharedPosts(post.id) // API

            // shared posts using workaround
            // TODO checking if value is not null is not elegant (it's done because when object is created browser window is spawned which is not necessary when only API is used)
            if (facebookProperties.getProperty("workaround-enabled") == "true" &&
                facebookSharedPosts !== null
            ) {
                if (facebook4jProperties.getProperty("api-commenting-enabled") == "false") {
                    logger.info("\tlooking into comments under fanpage post using workaround")
                    facebookSharedPosts!!.openPost(
                        post,
                        arrayListOf(FacebookSharedPosts.SharedPostStrategy.COMMENTS_OF_POSTS)
                    )
                }
                logger.info("\tlooking into shared posts of fanpage posts using workaround")
                facebookSharedPosts!!.openPost(
                    post,
                    arrayListOf(FacebookSharedPosts.SharedPostStrategy.CLICK_ON_SHARED_POSTS, FacebookSharedPosts.SharedPostStrategy.USE_SHARED_ENDPOINT)
                )
            }
            fpPostsCounter++
        }
    }

    fun printCommentsSummary() {
        if (facebook4jProperties.getProperty("enabled") == "true") {
            logger.info("added comment to ${facebookReplies.commentedPosts} comments via API")
        }
        if (facebookProperties.getProperty("workaround-enabled") == "true" &&
            facebookSharedPosts !== null
        ) {
            logger.info("added comment to ${facebookSharedPosts!!.commentedPosts} comments via shared posts workaround")
        }
        if ((facebook4jProperties.getProperty("enabled") == "true") || (facebookProperties.getProperty("workaround-enabled") == "true" &&
                    facebookSharedPosts !== null)
        ) {
            logger.info("fail to add comment to ${facebookReplies.commentsToBeReTried.size} post/comments")
        }
    }
}