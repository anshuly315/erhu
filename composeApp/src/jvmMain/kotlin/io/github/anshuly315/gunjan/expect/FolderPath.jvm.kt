package io.github.anshuly315.gunjan.expect

actual fun getDownloadFolderPath(): String = System.getProperty("user.home") + "/Downloads"