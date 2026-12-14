package com.sapuseven.untis.core.data.mapper

import com.sapuseven.untis.core.api.rest.model.Message
import com.sapuseven.untis.core.api.rest.model.MessageAttachment
import com.sapuseven.untis.core.api.rest.model.MessageAttachmentType
import com.sapuseven.untis.core.api.rest.model.MessagesPermissionsResponse
import com.sapuseven.untis.core.data.di.HttpConfigModule
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

internal class DirectMessageMapperTest {
	private val json = HttpConfigModule.provideJson()
	private val restBase = "https://school.example.invalid/WebUntis/api/rest"

	@Test
	fun jsonDeserialization_handlesContextualAttachmentAndPermissionTypes() {
		val permissionsRaw = """
			{
				"recipientOptions": "TEACHER",
				"recipientSearchMaxResult": 25,
				"canForbidReplies": true,
				"maxFileSize": 10485760,
				"maxFileCount": 3
			}
		""".trimIndent()
		val permissions = json.decodeFromString(MessagesPermissionsResponse.serializer(), permissionsRaw)
		assertEquals(10_485_760L, permissions.maxFileSize?.toLong())
		assertEquals(3, permissions.maxFileCount?.toInt())

		val messageRaw = """
			{
				"id": 701,
				"subject": "Syllabus & Homework",
				"content": "<p>See attached</p>",
				"hasAttachments": true,
				"isMessageRead": false,
				"isReplyAllowed": true,
				"attachments": [
					{
						"id": "att-1",
						"attachmentType": "STORAGE_ATTACHMENT",
						"fileName": "syllabus.pdf",
						"downloadUrl": "/WebUntis/api/rest/view/v1/messages/701/attachment/att-1"
					},
					{
						"id": "att-2",
						"attachmentType": "ONE_DRIVE",
						"name": "Slides.pptx",
						"downloadUrl": "https://onedrive.live.example/slides"
					}
				],
				"storageAttachments": [
					{
						"id": "att-1",
						"attachmentType": "STORAGE_ATTACHMENT",
						"fileName": "syllabus.pdf"
					},
					{
						"id": "att-3",
						"attachmentType": "STORAGE_ATTACHMENT",
						"name": "worksheet.docx"
					}
				],
				"blobAttachment": {
					"id": "blob-9",
					"attachmentType": "BLOB_ATTACHMENT",
					"fileName": "notes.txt"
				},
				"replyHistory": [
					{
						"id": 702,
						"content": "Got it, thanks",
						"storageAttachments": [
							{
								"id": "reply-att-1",
								"attachmentType": "STORAGE_ATTACHMENT",
								"fileName": "signed_form.jpg"
							}
						]
					}
				]
			}
		""".trimIndent()

		val domain = json.decodeFromString(Message.serializer(), messageRaw).toDomain(restBase)

		assertTrue(domain.hasAttachments)
		assertEquals(4, domain.attachments.size)

		val pdf = domain.attachments[0]
		assertEquals("syllabus.pdf", pdf.name)
		assertEquals("https://school.example.invalid/WebUntis/api/rest/view/v1/messages/701/attachment/att-1", pdf.url)
		assertEquals("att-1", pdf.storageId)
		assertEquals(701L, pdf.messageId)
		assertTrue(pdf.requiresAuth)

		val oneDrive = domain.attachments[1]
		assertEquals("Slides.pptx", oneDrive.name)
		assertEquals("https://onedrive.live.example/slides", oneDrive.url)
		assertFalse(oneDrive.requiresAuth)

		val worksheet = domain.attachments[2]
		assertEquals("worksheet.docx", worksheet.name)
		assertEquals("$restBase/view/v1/messages/701/attachment/att-3", worksheet.url)
		assertTrue(worksheet.requiresAuth)

		val blob = domain.attachments[3]
		assertEquals("notes.txt", blob.name)
		assertEquals("$restBase/view/v1/messages/701/attachment/blob", blob.url)
		assertTrue(blob.requiresAuth)

		assertEquals(1, domain.replyHistory.size)
		val replyAtt = domain.replyHistory.single().attachments.single()
		assertEquals("signed_form.jpg", replyAtt.name)
		assertEquals("$restBase/view/v1/messages/702/attachment/reply-att-1", replyAtt.url)
		assertTrue(replyAtt.requiresAuth)
	}

	@Test
	fun toDomain_toleratesUnknownAttachmentFieldsAndSynthesizesBlobUrl() {
		val msg = Message(
			id = 88L,
			blobAttachment = MessageAttachment(
				id = null,
				attachmentType = MessageAttachmentType.BLOB_ATTACHMENT,
				fileName = "report.pdf",
			),
		)

		val domain = msg.toDomain(restBase)
		assertTrue(domain.hasAttachments)
		assertEquals(1, domain.attachments.size)
		assertEquals("report.pdf", domain.attachments.single().name)
		assertEquals("$restBase/view/v1/messages/88/attachment/blob", domain.attachments.single().url)
		assertTrue(domain.attachments.single().requiresAuth)
	}
}
