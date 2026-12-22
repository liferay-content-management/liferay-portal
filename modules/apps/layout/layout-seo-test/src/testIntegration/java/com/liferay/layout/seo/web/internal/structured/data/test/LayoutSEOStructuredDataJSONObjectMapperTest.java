/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.seo.web.internal.structured.data.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.info.field.InfoField;
import com.liferay.info.field.type.BooleanInfoFieldType;
import com.liferay.info.field.type.DateInfoFieldType;
import com.liferay.info.field.type.DateTimeInfoFieldType;
import com.liferay.info.field.type.HTMLInfoFieldType;
import com.liferay.info.field.type.ImageInfoFieldType;
import com.liferay.info.field.type.InfoFieldType;
import com.liferay.info.field.type.NumberInfoFieldType;
import com.liferay.info.field.type.SelectInfoFieldType;
import com.liferay.info.field.type.TextInfoFieldType;
import com.liferay.info.form.InfoForm;
import com.liferay.info.localized.InfoLocalizedValue;
import com.liferay.layout.seo.model.LayoutSEOStructuredData;
import com.liferay.layout.seo.provider.LayoutSEOStructuredDataProvider;
import com.liferay.layout.seo.structured.data.LayoutSEOStructuredDataJSONObjectMapper;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import java.util.Objects;

import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.skyscreamer.jsonassert.JSONAssert;
import org.skyscreamer.jsonassert.JSONCompareMode;

/**
 * @author Mikel Lorza
 */
@RunWith(Arquillian.class)
public class LayoutSEOStructuredDataJSONObjectMapperTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Test
	public void testToSampleJSONObject() throws Exception {
		InfoForm infoForm = InfoForm.builder(
		).infoFieldSetEntry(
			_getInfoField(BooleanInfoFieldType.INSTANCE, "directApply")
		).infoFieldSetEntry(
			_getInfoField(DateInfoFieldType.INSTANCE, "datePosted")
		).infoFieldSetEntry(
			_getInfoField(DateTimeInfoFieldType.INSTANCE, "validThrough")
		).infoFieldSetEntry(
			_getInfoField(HTMLInfoFieldType.INSTANCE, "description")
		).infoFieldSetEntry(
			_getInfoField(ImageInfoFieldType.INSTANCE, "logo")
		).infoFieldSetEntry(
			_getInfoField(NumberInfoFieldType.INSTANCE, "minimumSalary")
		).infoFieldSetEntry(
			_getInfoField(SelectInfoFieldType.INSTANCE, "employmentType")
		).infoFieldSetEntry(
			_getInfoField(TextInfoFieldType.INSTANCE, "company")
		).infoFieldSetEntry(
			_getInfoField(TextInfoFieldType.INSTANCE, "region")
		).infoFieldSetEntry(
			_getInfoField(TextInfoFieldType.INSTANCE, "title")
		).build();

		long classPK = RandomTestUtil.randomLong();

		LayoutSEOStructuredDataProvider layoutSEOStructuredDataProvider =
			new LayoutSEOStructuredDataProvider() {

				@Override
				public LayoutSEOStructuredData getLayoutSEOStructuredData(
					long classPK) {

					return null;
				}

				@Override
				public String getTimeZoneId(
					long curClassPK, String infoFieldName, User user) {

					if ((curClassPK == classPK) &&
						Objects.equals(infoFieldName, "validThrough")) {

						return "Europe/Madrid";
					}

					return null;
				}

			};

		ThemeDisplay themeDisplay = new ThemeDisplay();

		JSONAssert.assertEquals(
			JSONUtil.put(
				"@context", "https://schema.org"
			).put(
				"@type", "JobPosting"
			).put(
				"baseSalary",
				JSONUtil.put(
					"@type", "MonetaryAmount"
				).put(
					"value",
					JSONUtil.put(
						"@type", "QuantitativeValue"
					).put(
						"minValue", 35000
					)
				)
			).put(
				"datePosted", "2026-12-24"
			).put(
				"description",
				"<p>Join our team to build the checkout of our online " +
					"store.</p>"
			).put(
				"directApply", true
			).put(
				"employmentType", "FULL_TIME"
			).put(
				"hiringOrganization",
				JSONUtil.put(
					"@type", "Organization"
				).put(
					"logo", "https://www.example.com/images/sample.jpg"
				).put(
					"name", "Example Company"
				)
			).put(
				"jobLocation",
				JSONUtil.put(
					"@type", "Place"
				).put(
					"address",
					JSONUtil.put(
						"@type", "PostalAddress"
					).put(
						"addressRegion", "Bizkaia"
					)
				)
			).put(
				"title", "Senior Frontend Developer"
			).put(
				"url", "https://www.example.com/web/site/sample"
			).put(
				"validThrough", "2026-12-24T18:30:00Z"
			).toString(),
			String.valueOf(
				_layoutSEOStructuredDataJSONObjectMapper.toSampleJSONObject(
					classPK,
					JSONUtil.put(
						"structuredDataProperties",
						JSONUtil.putAll(
							JSONUtil.put(
								"name", "baseSalary"
							).put(
								"structuredDataProperties",
								JSONUtil.putAll(
									JSONUtil.put(
										"name", "value"
									).put(
										"structuredDataProperties",
										JSONUtil.putAll(
											_getFieldKeyJSONObject(
												"minimumSalary", "minValue"))
									))
							),
							_getFieldKeyJSONObject("datePosted", "datePosted"),
							_getFieldKeyJSONObject(
								"description", "description"),
							_getFieldKeyJSONObject(
								"directApply", "directApply"),
							_getFieldKeyJSONObject(
								"employmentType", "employmentType"),
							JSONUtil.put(
								"name", "hiringOrganization"
							).put(
								"structuredDataProperties",
								JSONUtil.putAll(
									_getFieldKeyJSONObject("logo", "logo"),
									_getFieldKeyJSONObject("company", "name"))
							),
							JSONUtil.put(
								"name", "jobLocation"
							).put(
								"structuredDataProperties",
								JSONUtil.putAll(
									JSONUtil.put(
										"name", "address"
									).put(
										"structuredDataProperties",
										JSONUtil.putAll(
											_getFieldKeyJSONObject(
												"unsavedField",
												"addressLocality"),
											_getFieldKeyJSONObject(
												"region", "addressRegion"))
									))
							),
							_getFieldKeyJSONObject("title", "title"),
							_getFieldKeyJSONObject(
								"validThrough", "validThrough"))
					).put(
						"type", "JobPosting"
					).toString(),
					infoForm, layoutSEOStructuredDataProvider, LocaleUtil.US,
					themeDisplay)),
			JSONCompareMode.STRICT);

		JSONAssert.assertEquals(
			JSONUtil.put(
				"@context", "https://schema.org"
			).put(
				"@type", "Article"
			).put(
				"author",
				JSONUtil.put(
					"@type", "Person"
				).put(
					"name", "Jane Doe"
				)
			).put(
				"dateModified", "2026-11-12T16:20:00Z"
			).put(
				"datePublished", "2026-11-05T08:00:00Z"
			).put(
				"headline", "Five Things We Learned Redesigning Our Checkout"
			).put(
				"inLanguage", "es-ES"
			).put(
				"url", "https://www.example.com/web/site/sample"
			).toString(),
			String.valueOf(
				_layoutSEOStructuredDataJSONObjectMapper.toSampleJSONObject(
					classPK,
					JSONUtil.put(
						"structuredDataProperties",
						JSONUtil.putAll(
							_getFieldKeyJSONObject("title", "headline"))
					).put(
						"type", "Article"
					).toString(),
					infoForm, layoutSEOStructuredDataProvider, LocaleUtil.SPAIN,
					themeDisplay)),
			JSONCompareMode.STRICT);
	}

	private JSONObject _getFieldKeyJSONObject(String fieldKey, String name) {
		return JSONUtil.put(
			"fieldKey", fieldKey
		).put(
			"name", name
		);
	}

	private InfoField<?> _getInfoField(
		InfoFieldType infoFieldType, String name) {

		return InfoField.builder(
		).infoFieldType(
			infoFieldType
		).namespace(
			""
		).name(
			name
		).labelInfoLocalizedValue(
			InfoLocalizedValue.singleValue("Label " + name)
		).build();
	}

	@Inject
	private LayoutSEOStructuredDataJSONObjectMapper
		_layoutSEOStructuredDataJSONObjectMapper;

}