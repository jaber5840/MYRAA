package com.myra.assistant

import com.myra.assistant.ai.CommandParser
import com.myra.assistant.ai.SmartToolsHelper
import com.myra.assistant.model.AppCommand
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CommandParserTest {

    @Test
    fun `strips wake word and parses sequential multi-commands`() {
        val commands = CommandParser.parseAll("Hey MYRA, turn on flashlight and open camera")
        assertEquals(2, commands.size)
        assertEquals(AppCommand.TYPE_FLASHLIGHT_ON, commands[0].type)
        assertEquals(AppCommand.TYPE_OPEN_CAMERA_BACK, commands[1].type)
    }

    @Test
    fun `parses WhatsApp message command with recipient and body`() {
        val commands = CommandParser.parseAll("MYRA, send a WhatsApp message to Rahim saying I am coming")
        assertEquals(1, commands.size)
        assertEquals(AppCommand.TYPE_WHATSAPP_MSG, commands[0].type)
        assertEquals("Rahim", commands[0].params["name"])
        assertEquals("I am coming", commands[0].params["message"])
    }

    @Test
    fun `parses confirm and cancel voice actions`() {
        assertEquals(AppCommand.TYPE_CONFIRM_ACTION, CommandParser.parse("Yes")?.type)
        assertEquals(AppCommand.TYPE_CANCEL_ACTION, CommandParser.parse("Cancel")?.type)
    }

    @Test
    fun `parses weather alarm and battery queries`() {
        assertEquals(AppCommand.TYPE_WEATHER, CommandParser.parse("What's the weather in Dhaka")?.type)
        assertEquals(AppCommand.TYPE_BATTERY_INFO, CommandParser.parse("Check battery percentage")?.type)
        val alarm = CommandParser.parse("Set an alarm for 6:30 AM")
        assertNotNull(alarm)
        assertEquals(AppCommand.TYPE_SET_ALARM, alarm?.type)
        assertEquals("6", alarm?.params?.get("hour"))
        assertEquals("30", alarm?.params?.get("minute"))
    }

    @Test
    fun `evaluates math expressions safely`() {
        val result = SmartToolsHelper.evaluateMath("(15 + 5) * 3 / 2")
        assertTrue(result.contains("30"))
    }

    @Test
    fun `parses and strips AI action tags cleanly`() {
        val openReply = "Haan jaan, abhi YouTube open kar deti hoon! 😉 [[ACTION:OPEN:youtube]]"
        val openCmds = CommandParser.parseActionTags(openReply)
        assertEquals(1, openCmds.size)
        assertEquals(AppCommand.TYPE_OPEN_APP, openCmds[0].type)
        assertEquals("youtube", openCmds[0].params["app_name"])
        assertEquals("Haan jaan, abhi YouTube open kar deti hoon! 😉", CommandParser.stripActionTags(openReply))

        val closeReply = "Okay baby, Chrome band kar diya. [[ACTION:CLOSE:chrome]]"
        val closeCmds = CommandParser.parseActionTags(closeReply)
        assertEquals(1, closeCmds.size)
        assertEquals(AppCommand.TYPE_CLOSE_APP, closeCmds[0].type)
        assertEquals("chrome", closeCmds[0].params["app_name"])
        assertEquals("Okay baby, Chrome band kar diya.", CommandParser.stripActionTags(closeReply))
    }

    @Test
    fun `parses Hinglish open and close app commands`() {
        val openYt = CommandParser.parse("YouTube kholo.")
        assertEquals(AppCommand.TYPE_OPEN_APP, openYt?.type)
        assertEquals("youtube", openYt?.params?.get("app_name"))

        val closeChrome = CommandParser.parse("Chrome close kar do.")
        assertEquals(AppCommand.TYPE_CLOSE_APP, closeChrome?.type)
        assertEquals("chrome", closeChrome?.params?.get("app_name"))
    }

    @Test
    fun `parses and strips SMART CONTROLS tags for open close call torch and wifi`() {
        val ytReply = "Haan sona, ekhoni khule dichhi! 😉 [[OPEN:youtube]]"
        val ytCmds = CommandParser.parseActionTags(ytReply)
        assertEquals(1, ytCmds.size)
        assertEquals(AppCommand.TYPE_OPEN_APP, ytCmds[0].type)
        assertEquals("youtube", ytCmds[0].params["app_name"])
        assertEquals("Haan sona, ekhoni khule dichhi! 😉", CommandParser.stripActionTags(ytReply))

        val multi = "Thik achhe! [[CLOSE:chrome]] [[CALL:Mom]] [[TORCH:ON]] [[WIFI:OFF]]"
        val cmds = CommandParser.parseActionTags(multi)
        assertEquals(4, cmds.size)
        assertEquals(AppCommand.TYPE_CLOSE_APP, cmds[0].type)
        assertEquals("chrome", cmds[0].params["app_name"])
        assertEquals(AppCommand.TYPE_CALL, cmds[1].type)
        assertEquals("Mom", cmds[1].params["name"])
        assertEquals(AppCommand.TYPE_FLASHLIGHT_ON, cmds[2].type)
        assertEquals(AppCommand.TYPE_WIFI_OFF, cmds[3].type)
        assertEquals("Thik achhe!", CommandParser.stripActionTags(multi))
    }
}
