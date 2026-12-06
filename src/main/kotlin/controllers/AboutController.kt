package controllers

import ui.JActionLabel
import ui.JLinkLabel
import utils.PackageMetadata
import java.awt.Dimension
import java.awt.Frame
import java.awt.font.TextAttribute
import javax.swing.BorderFactory
import javax.swing.Box
import javax.swing.BoxLayout
import javax.swing.JDialog
import javax.swing.JLabel
import javax.swing.JPanel
import javax.swing.SwingConstants

class AboutController(val owner: Frame, title: String) : JDialog(owner, title) {
    init {
        layout = BoxLayout(contentPane, BoxLayout.PAGE_AXIS)
        defaultCloseOperation = DISPOSE_ON_CLOSE

        Box.createGlue().let(::add)
        JLabel(PackageMetadata.NAME, SwingConstants.CENTER).apply {
            alignmentX = CENTER_ALIGNMENT
            font = font.deriveFont(18f)
        }.let(::add)
        JLabel("2004 to May 2006 RuneScape caches", SwingConstants.CENTER).apply {
            alignmentX = CENTER_ALIGNMENT
            font = font.deriveFont(14f)
        }.let(::add)
        JLabel("Version " + PackageMetadata.VERSION + " (forked after upstream 2.4.2)", SwingConstants.CENTER).apply {
            alignmentX = CENTER_ALIGNMENT
        }.let(::add)
        JLabel("Fork focused on 2004 to May 2006 caches, by ShaanOSRS", SwingConstants.CENTER).apply {
            alignmentX = CENTER_ALIGNMENT
        }.let(::add)
        JLabel("Original project:", SwingConstants.CENTER).apply {
            alignmentX = CENTER_ALIGNMENT
        }.let(::add)
        JLinkLabel("https://github.com/ConnorDY/OSRS-Environment-Exporter", align = SwingConstants.CENTER).apply {
            alignmentX = CENTER_ALIGNMENT
        }.let(::add)
        Box.createRigidArea(Dimension(20, 20)).let(::add)
        JLabel(
            "<html>This application exports RuneScape 2 map areas (2004 to May 2006)" +
                " so they can be used in 3D modelling programs like Blender.</html>",
            SwingConstants.CENTER
        ).apply {
            alignmentX = CENTER_ALIGNMENT
            border = BorderFactory.createEmptyBorder(0, 20, 0, 20)
        }.let(::add)

        Box.createRigidArea(Dimension(20, 20)).let(::add)

        headingLabel("Credits").let(::add)
        sideBySide(
            JLabel("Fork of "),
            JLinkLabel("https://github.com/ConnorDY/OSRS-Environment-Exporter", "ConnorDY's OSRS-Environment-Exporter"),
            JLabel(" and its contributors."),
        ).let(::add)
        sideBySide(
            JLabel("Original idea by "),
            JLinkLabel("https://twitter.com/TrillionStudios", "Trillion"),
            JLabel("."),
        ).let(::add)
        sideBySide(
            JLabel("Based on "),
            JLinkLabel("https://github.com/tpetrychyn/osrs-map-editor", "@tpetrychyn's OSRS Map Editor"),
            JLabel("."),
        ).let(::add)
        sideBySide(
            JLabel("Using changes from "),
            JLinkLabel("https://github.com/partyvaper/osrs-map-editor", "@partyvaper's fork"),
            JLabel("."),
        ).let(::add)
        sideBySide(
            JLabel("Old caches and downloads from the "),
            JLinkLabel("https://archive.openrs2.org/", "OpenRS2 Archive"),
            JLabel("."),
        ).let(::add)
        Box.createGlue().let(::add)

        headingLabel("Licenses").let(::add)
        JLabel("This program is free software licensed under the GNU GPL v3, as is this fork.", SwingConstants.CENTER).apply {
            alignmentX = CENTER_ALIGNMENT
        }.let(::add)
        sideBySide(
            JLabel("This application uses code from "),
            JLinkLabel("https://runelite.net/", "RuneLite"),
            JLabel(" licensed under the "),
            JActionLabel("BSD 2-Clause").apply {
                addActionListener { showLicense("RuneLite") }
            },
            JLabel(" license."),
        ).let(::add)
        sideBySide(
            JLabel("This application uses code from "),
            JLinkLabel("https://github.com/kfricilone/OpenRS/blob/master/source/net/openrs/cache/type/ConfigArchive.java", "Kyle Fricilone's OpenRS fork"),
            JLabel(", these parts licensed under the "),
            JActionLabel("MIT").apply {
                addActionListener { showLicense("OpenRS") }
            },
            JLabel(" license."),
        ).let(::add)
        Box.createGlue().let(::add)

        pack()
        // Size to the content (height) but keep a sensible minimum width.
        size = Dimension(maxOf(width, 640), height + 20)
    }

    private fun headingLabel(text: String) =
        JLabel(text).apply {
            font = font.deriveFont(font.attributes + (TextAttribute.UNDERLINE to TextAttribute.UNDERLINE_ON))
            alignmentX = CENTER_ALIGNMENT
        }

    private fun sideBySide(vararg items: JLabel) = JPanel().apply {
        layout = BoxLayout(this, BoxLayout.LINE_AXIS)
        items.forEach(::add)
    }

    private fun showLicense(project: String) {
        val licenseDialog = LicenseViewerController(owner, "$project License", project)
        licenseDialog.setLocationRelativeTo(owner)
        licenseDialog.isVisible = true
    }
}
