/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.seo.web.internal.servlet.taglib.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.document.library.helper.DLURLHelper;
import com.liferay.document.library.kernel.model.DLFolderConstants;
import com.liferay.document.library.kernel.service.DLAppLocalService;
import com.liferay.info.constants.InfoDisplayWebKeys;
import com.liferay.info.field.InfoField;
import com.liferay.info.field.InfoFieldValue;
import com.liferay.info.field.type.DateInfoFieldType;
import com.liferay.info.field.type.DateTimeInfoFieldType;
import com.liferay.info.field.type.FileInfoFieldType;
import com.liferay.info.field.type.HTMLInfoFieldType;
import com.liferay.info.field.type.ImageInfoFieldType;
import com.liferay.info.field.type.InfoFieldType;
import com.liferay.info.field.type.NumberInfoFieldType;
import com.liferay.info.field.type.PicklistSelectInfoFieldType;
import com.liferay.info.field.type.TextInfoFieldType;
import com.liferay.info.item.InfoItemClassDetails;
import com.liferay.info.item.InfoItemDetails;
import com.liferay.info.item.InfoItemFieldValues;
import com.liferay.info.item.InfoItemReference;
import com.liferay.info.item.provider.InfoItemFieldValuesProvider;
import com.liferay.info.localized.InfoLocalizedValue;
import com.liferay.info.type.KeyLocalizedLabelPair;
import com.liferay.info.type.WebImage;
import com.liferay.layout.page.template.model.LayoutPageTemplateEntry;
import com.liferay.layout.page.template.test.util.DisplayPageTemplateTestUtil;
import com.liferay.layout.seo.model.LayoutSEOStructuredData;
import com.liferay.layout.seo.provider.LayoutSEOStructuredDataProvider;
import com.liferay.layout.seo.service.LayoutSEOStructuredDataLocalService;
import com.liferay.layout.test.util.ContentLayoutTestUtil;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.repository.model.FileEntry;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.LayoutLocalService;
import com.liferay.portal.kernel.servlet.taglib.DynamicInclude;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.FeatureFlagTestUtil;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.ArrayUtil;
import com.liferay.portal.kernel.util.ContentTypes;
import com.liferay.portal.kernel.util.HashMapDictionaryBuilder;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.rule.FeatureFlag;
import com.liferay.portal.test.rule.FeatureFlags;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import java.math.BigDecimal;

import java.time.LocalDateTime;
import java.time.ZoneOffset;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Objects;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.osgi.framework.Bundle;
import org.osgi.framework.BundleContext;
import org.osgi.framework.FrameworkUtil;
import org.osgi.framework.ServiceRegistration;

import org.skyscreamer.jsonassert.JSONAssert;
import org.skyscreamer.jsonassert.JSONCompareMode;

import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * @author Mikel Lorza
 */
@FeatureFlags(featureFlags = @FeatureFlag("LPD-114736"))
@RunWith(Arquillian.class)
public class LayoutSEOStructuredDataTopHeadDynamicIncludeTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Test
	public void testInclude() throws Exception {
		Bundle bundle = FrameworkUtil.getBundle(
			LayoutSEOStructuredDataTopHeadDynamicIncludeTest.class);

		BundleContext bundleContext = bundle.getBundleContext();

		Group group = GroupTestUtil.addGroup();

		LayoutPageTemplateEntry layoutPageTemplateEntry =
			DisplayPageTemplateTestUtil.addDisplayPageTemplate(
				group.getGroupId());

		Layout layout = _layoutLocalService.getLayout(
			layoutPageTemplateEntry.getPlid());

		String className = RandomTestUtil.randomString();

		ServiceRegistration<?> infoItemFieldValuesProviderServiceRegistration =
			bundleContext.registerService(
				InfoItemFieldValuesProvider.class,
				(InfoItemFieldValuesProvider<Object>)
					infoItem -> InfoItemFieldValues.builder(
					).infoFieldValues(
						_infoFieldValues
					).infoItemReference(
						new InfoItemReference(
							className, RandomTestUtil.randomLong())
					).build(),
				HashMapDictionaryBuilder.<String, Object>put(
					"item.class.name", className
				).build());

		Layout draftLayout = layout.fetchDraftLayout();

		ServiceRegistration<LayoutSEOStructuredDataProvider>
			layoutSEOStructuredDataProviderServiceRegistration =
				bundleContext.registerService(
					LayoutSEOStructuredDataProvider.class,
					new TestLayoutSEOStructuredDataProvider(
						draftLayout.getPlid(), layout.getPlid()),
					HashMapDictionaryBuilder.<String, Object>put(
						"model.class.name", Layout.class.getName()
					).put(
						"service.ranking", Integer.MAX_VALUE
					).build());

		try {
			_testIncludeArticle(className, group, layout);
			_testIncludeEvent(className, group, layout);
			_testIncludeJobPosting(className, group, layout);
			_testIncludeWithoutStructuredData(className, group, layout);
		}
		finally {
			infoItemFieldValuesProviderServiceRegistration.unregister();
			layoutSEOStructuredDataProviderServiceRegistration.unregister();
		}
	}

	private InfoFieldValue<Object> _addInfoFieldValue(
		InfoFieldType infoFieldType, String name, Object value) {

		InfoFieldValue<Object> infoFieldValue = new InfoFieldValue<>(
			InfoField.builder(
			).infoFieldType(
				infoFieldType
			).namespace(
				""
			).name(
				name
			).build(),
			value);

		_infoFieldValues.add(infoFieldValue);

		return infoFieldValue;
	}

	private void _addOrUpdateLayoutSEOStructuredData(
			JSONObject dataJSONObject, boolean enabled, Group group)
		throws Exception {

		_layoutSEOStructuredData =
			_layoutSEOStructuredDataLocalService.
				addOrUpdateLayoutSEOStructuredData(
					TestPropsValues.getUserId(), group.getGroupId(),
					_portal.getClassNameId(Layout.class),
					RandomTestUtil.randomLong(), dataJSONObject.toString(),
					enabled,
					ServiceContextTestUtil.getServiceContext(
						group.getGroupId()));
	}

	private void _assertInclude(
			String className, JSONObject expectedJSONObject, Group group,
			Layout layout)
		throws Exception {

		String content = _include(className, group, layout);

		Assert.assertTrue(
			content,
			content.startsWith("<script type=\"application/ld+json\">"));
		Assert.assertTrue(content, content.endsWith("</script>"));

		JSONAssert.assertEquals(
			expectedJSONObject.toString(),
			content.substring(
				"<script type=\"application/ld+json\">".length(),
				content.length() - "</script>".length()),
			JSONCompareMode.STRICT);
	}

	private Date _getDate(LocalDateTime localDateTime) {
		return Date.from(localDateTime.toInstant(ZoneOffset.UTC));
	}

	private JSONObject _getExpectedJSONObject(
			ThemeDisplay themeDisplay, String type)
		throws Exception {

		return JSONUtil.put(
			"@context", "https://schema.org"
		).put(
			"@type", type
		).put(
			"inLanguage", LocaleUtil.toW3cLanguageId(themeDisplay.getLocale())
		).put(
			"url",
			_portal.getCanonicalURL(
				_portal.getCurrentCompleteURL(
					_getMockHttpServletRequest(themeDisplay)),
				themeDisplay, themeDisplay.getLayout(), false, false)
		);
	}

	private MockHttpServletRequest _getMockHttpServletRequest(
		ThemeDisplay themeDisplay) {

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		mockHttpServletRequest.setAttribute(
			WebKeys.THEME_DISPLAY, themeDisplay);

		themeDisplay.setRequest(mockHttpServletRequest);

		return mockHttpServletRequest;
	}

	private ThemeDisplay _getThemeDisplay(Group group, Layout layout)
		throws Exception {

		return ContentLayoutTestUtil.getThemeDisplay(
			_companyLocalService.getCompany(group.getCompanyId()), group,
			layout);
	}

	private String _include(String className, Group group, Layout layout)
		throws Exception {

		MockHttpServletRequest mockHttpServletRequest =
			_getMockHttpServletRequest(_getThemeDisplay(group, layout));

		mockHttpServletRequest.setAttribute(
			InfoDisplayWebKeys.INFO_ITEM, _infoItem);
		mockHttpServletRequest.setAttribute(
			InfoDisplayWebKeys.INFO_ITEM_DETAILS,
			new InfoItemDetails(
				new InfoItemClassDetails(className),
				new InfoItemReference(className, RandomTestUtil.randomLong())));

		MockHttpServletResponse mockHttpServletResponse =
			new MockHttpServletResponse();

		_dynamicInclude.include(
			mockHttpServletRequest, mockHttpServletResponse,
			"/html/common/themes/top_head.jsp#pre");

		return mockHttpServletResponse.getContentAsString();
	}

	private void _testIncludeArticle(
			String className, Group group, Layout layout)
		throws Exception {

		// With a display date, the display date is the date published

		_infoFieldValues.clear();

		String author = RandomTestUtil.randomString();

		_addInfoFieldValue(TextInfoFieldType.INSTANCE, "author", author);

		Date createDate = _getDate(LocalDateTime.of(2026, 12, 1, 9, 30, 15));

		_addInfoFieldValue(
			DateInfoFieldType.INSTANCE, "createDate", createDate);

		InfoFieldValue<Object> displayDateInfoFieldValue = _addInfoFieldValue(
			DateTimeInfoFieldType.INSTANCE, "displayDate",
			LocalDateTime.of(2026, 12, 2, 9, 0));

		String headline = RandomTestUtil.randomString();

		_addInfoFieldValue(TextInfoFieldType.INSTANCE, "headline", headline);

		FileEntry fileEntry = _dlAppLocalService.addFileEntry(
			null, TestPropsValues.getUserId(), group.getGroupId(),
			DLFolderConstants.DEFAULT_PARENT_FOLDER_ID,
			RandomTestUtil.randomString() + ".txt", ContentTypes.TEXT_PLAIN,
			RandomTestUtil.randomBytes(), null, null, null,
			ServiceContextTestUtil.getServiceContext(group.getGroupId()));

		_addInfoFieldValue(
			FileInfoFieldType.INSTANCE, "image", fileEntry.getFileEntryId());

		_addInfoFieldValue(
			DateInfoFieldType.INSTANCE, "modifiedDate",
			_getDate(LocalDateTime.of(2026, 12, 3, 10, 0)));

		_addOrUpdateLayoutSEOStructuredData(
			JSONUtil.put(
				"structuredDataProperties",
				JSONUtil.putAll(
					JSONUtil.put(
						"fieldKey", "headline"
					).put(
						"name", "headline"
					),
					JSONUtil.put(
						"fieldKey", "image"
					).put(
						"name", "image"
					))
			).put(
				"type", "Article"
			),
			true, group);

		ThemeDisplay themeDisplay = _getThemeDisplay(group, layout);

		JSONObject expectedJSONObject = _getExpectedJSONObject(
			themeDisplay, "Article"
		).put(
			"author",
			JSONUtil.put(
				"@type", "Person"
			).put(
				"name", author
			)
		).put(
			"dateModified", "2026-12-03T10:00:00Z"
		).put(
			"datePublished", "2026-12-02T08:00:00Z"
		).put(
			"headline", headline
		).put(
			"image",
			_dlURLHelper.getPreviewURL(
				fileEntry, fileEntry.getFileVersion(), themeDisplay,
				StringPool.BLANK)
		);

		_assertInclude(className, expectedJSONObject, group, layout);

		// Without a display date, the creation date is the date published

		_infoFieldValues.remove(displayDateInfoFieldValue);

		_addInfoFieldValue(DateTimeInfoFieldType.INSTANCE, "displayDate", null);

		expectedJSONObject.put("datePublished", "2026-12-01T09:30:15Z");

		_assertInclude(className, expectedJSONObject, group, layout);

		// Without the file entry of the image, there is no image

		_dlAppLocalService.deleteFileEntry(fileEntry.getFileEntryId());

		expectedJSONObject.remove("image");

		_assertInclude(className, expectedJSONObject, group, layout);
	}

	private void _testIncludeEvent(String className, Group group, Layout layout)
		throws Exception {

		_infoFieldValues.clear();

		String city = RandomTestUtil.randomString();

		_addInfoFieldValue(TextInfoFieldType.INSTANCE, "city", city);

		_addInfoFieldValue(
			HTMLInfoFieldType.INSTANCE, "description",
			"<p>A <strong>winter</strong> concert</p>");
		_addInfoFieldValue(
			DateInfoFieldType.INSTANCE, "endDate",
			_getDate(LocalDateTime.of(2026, 12, 25, 0, 0)));
		_addInfoFieldValue(
			PicklistSelectInfoFieldType.INSTANCE, "eventStatus",
			List.of(
				new KeyLocalizedLabelPair(
					"eventScheduled",
					InfoLocalizedValue.singleValue(
						RandomTestUtil.randomString()))));

		String imageURL = "/" + RandomTestUtil.randomString();

		_addInfoFieldValue(
			ImageInfoFieldType.INSTANCE, "image", new WebImage(imageURL));

		String name = StringBundler.concat(
			RandomTestUtil.randomString(), " </script> ",
			RandomTestUtil.randomString());

		_addInfoFieldValue(TextInfoFieldType.INSTANCE, "name", name);

		_addInfoFieldValue(TextInfoFieldType.INSTANCE, "postalCode", "");
		_addInfoFieldValue(
			NumberInfoFieldType.INSTANCE, "price", new BigDecimal("25.5"));
		_addInfoFieldValue(
			DateTimeInfoFieldType.INSTANCE, "startDate",
			LocalDateTime.of(2026, 12, 24, 18, 30));
		_addInfoFieldValue(
			DateTimeInfoFieldType.INSTANCE, "validFrom",
			LocalDateTime.of(2026, 11, 1, 10, 0));

		String locationName = RandomTestUtil.randomString();

		_addOrUpdateLayoutSEOStructuredData(
			JSONUtil.put(
				"structuredDataProperties",
				JSONUtil.putAll(
					JSONUtil.put(
						"fieldKey", "description"
					).put(
						"name", "description"
					),
					JSONUtil.put(
						"fieldKey", "endDate"
					).put(
						"name", "endDate"
					),
					JSONUtil.put(
						"fieldKey", "eventStatus"
					).put(
						"name", "eventStatus"
					),
					JSONUtil.put(
						"fieldKey", "image"
					).put(
						"name", "image"
					),
					JSONUtil.put(
						"name", "location"
					).put(
						"structuredDataProperties",
						JSONUtil.putAll(
							JSONUtil.put(
								"name", "address"
							).put(
								"structuredDataProperties",
								JSONUtil.putAll(
									JSONUtil.put(
										"fieldKey", "city"
									).put(
										"name", "addressLocality"
									),
									JSONUtil.put(
										"fieldKey", "postalCode"
									).put(
										"name", "postalCode"
									),
									JSONUtil.put(
										"fieldKey",
										RandomTestUtil.randomString()
									).put(
										"name", "streetAddress"
									))
							).put(
								"type", "PostalAddress"
							),
							JSONUtil.put(
								"name", "name"
							).put(
								"value", locationName
							))
					).put(
						"type", "Place"
					),
					JSONUtil.put(
						"fieldKey", "name"
					).put(
						"name", "name"
					),
					JSONUtil.put(
						"name", "offers"
					).put(
						"structuredDataProperties",
						JSONUtil.putAll(
							JSONUtil.put(
								"name", "availability"
							).put(
								"value", "in stock"
							),
							JSONUtil.put(
								"fieldKey", "price"
							).put(
								"name", "price"
							),
							JSONUtil.put(
								"fieldKey", "validFrom"
							).put(
								"name", "validFrom"
							))
					).put(
						"type", "Offer"
					),
					JSONUtil.put(
						"name", "organizer"
					).put(
						"structuredDataProperties",
						JSONUtil.putAll(
							JSONUtil.put(
								"fieldKey", RandomTestUtil.randomString()
							).put(
								"name", "name"
							))
					).put(
						"type", "Organization"
					),
					JSONUtil.put(
						"fieldKey", "startDate"
					).put(
						"name", "startDate"
					))
			).put(
				"type", "Event"
			),
			true, group);

		String content = _include(className, group, layout);

		Assert.assertFalse(content, content.contains(name));

		ThemeDisplay themeDisplay = _getThemeDisplay(group, layout);

		_assertInclude(
			className,
			_getExpectedJSONObject(
				themeDisplay, "Event"
			).put(
				"description", "A winter concert"
			).put(
				"endDate", "2026-12-25"
			).put(
				"eventStatus", "EventScheduled"
			).put(
				"image", themeDisplay.getPortalURL() + imageURL
			).put(
				"location",
				JSONUtil.put(
					"@type", "Place"
				).put(
					"address",
					JSONUtil.put(
						"@type", "PostalAddress"
					).put(
						"addressLocality", city
					)
				).put(
					"name", locationName
				)
			).put(
				"name", name
			).put(
				"offers",
				JSONUtil.put(
					"@type", "Offer"
				).put(
					"availability", "InStock"
				).put(
					"price", 25.5
				).put(
					"validFrom", "2026-11-01T10:00:00"
				)
			).put(
				"startDate", "2026-12-24T17:30:00Z"
			),
			group, layout);
	}

	private void _testIncludeJobPosting(
			String className, Group group, Layout layout)
		throws Exception {

		_infoFieldValues.clear();

		_addInfoFieldValue(
			DateInfoFieldType.INSTANCE, "datePosted",
			_getDate(LocalDateTime.of(2026, 12, 18, 0, 0)));
		_addInfoFieldValue(
			HTMLInfoFieldType.INSTANCE, "description",
			"<p>Join us</p><ul><li>Java</li></ul>");
		_addInfoFieldValue(
			TextInfoFieldType.INSTANCE, "employmentType", "Full-time");
		_addInfoFieldValue(
			TextInfoFieldType.INSTANCE, "jobLocationType",
			RandomTestUtil.randomString());

		String title = RandomTestUtil.randomString();

		_addInfoFieldValue(TextInfoFieldType.INSTANCE, "title", title);

		_addOrUpdateLayoutSEOStructuredData(
			JSONUtil.put(
				"structuredDataProperties",
				JSONUtil.putAll(
					JSONUtil.put(
						"fieldKey", "datePosted"
					).put(
						"name", "datePosted"
					),
					JSONUtil.put(
						"fieldKey", "description"
					).put(
						"name", "description"
					),
					JSONUtil.put(
						"fieldKey", "employmentType"
					).put(
						"name", "employmentType"
					),
					JSONUtil.put(
						"fieldKey", "jobLocationType"
					).put(
						"name", "jobLocationType"
					),
					JSONUtil.put(
						"fieldKey", "title"
					).put(
						"name", "title"
					))
			).put(
				"type", "JobPosting"
			),
			true, group);

		JSONObject expectedJSONObject = _getExpectedJSONObject(
			_getThemeDisplay(group, layout), "JobPosting"
		).put(
			"datePosted", "2026-12-18"
		).put(
			"description", "<p>Join us</p><ul><li>Java</li></ul>"
		).put(
			"employmentType", "FULL_TIME"
		).put(
			"title", title
		);

		expectedJSONObject.remove("inLanguage");

		_assertInclude(className, expectedJSONObject, group, layout);
	}

	private void _testIncludeWithoutStructuredData(
			String className, Group group, Layout layout)
		throws Exception {

		// Disabled configuration

		_infoFieldValues.clear();

		_addOrUpdateLayoutSEOStructuredData(
			JSONUtil.put("type", "Article"), false, group);

		Assert.assertEquals("", _include(className, group, layout));

		// Draft layout

		_addOrUpdateLayoutSEOStructuredData(
			JSONUtil.put("type", "Article"), true, group);

		Assert.assertEquals(
			"", _include(className, group, layout.fetchDraftLayout()));

		// Enabled configuration

		_addOrUpdateLayoutSEOStructuredData(
			JSONUtil.put("type", "Article"), true, group);

		_assertInclude(
			className,
			_getExpectedJSONObject(_getThemeDisplay(group, layout), "Article"),
			group, layout);

		// Feature flag disabled

		try (SafeCloseable safeCloseable =
				FeatureFlagTestUtil.setFeatureFlagsWithSafeCloseable(
					false, "LPD-114736")) {

			Assert.assertEquals("", _include(className, group, layout));
		}

		// Layout that is not a display page

		Assert.assertEquals(
			"",
			_include(
				className, group, LayoutTestUtil.addTypeContentLayout(group)));

		// No configuration

		_layoutSEOStructuredData = null;

		Assert.assertEquals("", _include(className, group, layout));
	}

	@Inject
	private CompanyLocalService _companyLocalService;

	@Inject
	private DLAppLocalService _dlAppLocalService;

	@Inject
	private DLURLHelper _dlURLHelper;

	@Inject(
		filter = "component.name=com.liferay.layout.seo.web.internal.servlet.taglib.LayoutSEOStructuredDataTopHeadDynamicInclude"
	)
	private DynamicInclude _dynamicInclude;

	private final List<InfoFieldValue<Object>> _infoFieldValues =
		new ArrayList<>();
	private final Object _infoItem = new Object();

	@Inject
	private LayoutLocalService _layoutLocalService;

	private LayoutSEOStructuredData _layoutSEOStructuredData;

	@Inject
	private LayoutSEOStructuredDataLocalService
		_layoutSEOStructuredDataLocalService;

	@Inject
	private Portal _portal;

	private class TestLayoutSEOStructuredDataProvider
		implements LayoutSEOStructuredDataProvider {

		public TestLayoutSEOStructuredDataProvider(long... plids) {
			_plids = plids;
		}

		@Override
		public LayoutSEOStructuredData getLayoutSEOStructuredData(
			long classPK) {

			if (!ArrayUtil.contains(_plids, classPK)) {
				return null;
			}

			return _layoutSEOStructuredData;
		}

		@Override
		public String getTimeZoneId(
			long classPK, String infoFieldName, User user) {

			if (Objects.equals(infoFieldName, "displayDate") ||
				Objects.equals(infoFieldName, "startDate")) {

				return "Europe/Madrid";
			}

			return null;
		}

		@Override
		public boolean isSupported(long classPK) {
			return true;
		}

		private final long[] _plids;

	}

}