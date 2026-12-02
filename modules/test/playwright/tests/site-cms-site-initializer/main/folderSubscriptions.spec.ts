/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {expect, mergeTests} from '@playwright/test';

import {dataApiHelpersTest} from '../../../fixtures/dataApiHelpersTest';
import {featureFlagsTest} from '../../../fixtures/featureFlagsTest';
import {loginTest} from '../../../fixtures/loginTest';
import getRandomString from '../../../utils/getRandomString';
import {waitForAlert} from '../../../utils/waitForAlert';
import {cmsPagesTest} from './fixtures/cmsPagesTest';

const test = mergeTests(
	cmsPagesTest,
	dataApiHelpersTest,
	featureFlagsTest({
		'LPD-103654': {enabled: true},
	}),
	loginTest()
);

test(
	'Can subscribe to and unsubscribe from a folder',
	{tag: '@LPD-117491'},
	async ({apiHelpers, assetsPage, page}) => {
		const parentFolderTitle = getRandomString();

		const parentFolder =
			await apiHelpers.objectFolder.createObjectEntryFolder({
				parentObjectEntryFolderExternalReferenceCode: 'L_FILES',
				scopeKey: 'Default',
				title: parentFolderTitle,
			});

		const childFolderTitle = getRandomString();

		await apiHelpers.objectFolder.createObjectEntryFolder({
			parentObjectEntryFolderExternalReferenceCode:
				parentFolder.externalReferenceCode,
			scopeKey: 'Default',
			title: childFolderTitle,
		});

		await test.step('Subscribe to the parent folder from its actions menu', async () => {
			await assetsPage.gotoFiles();

			await assetsPage.execCardItemAction({
				action: 'Subscribe',
				filter: parentFolderTitle,
			});

			await waitForAlert(
				page,
				`Success:You have successfully subscribed to ${parentFolderTitle}.`
			);

			await assetsPage
				.getCardItem(parentFolderTitle)
				.getByLabel(`${parentFolderTitle} Actions`)
				.click();

			await expect(
				page.getByRole('menuitem', {exact: true, name: 'Unsubscribe'})
			).toBeEnabled();

			await expect(
				page.getByRole('menuitem', {exact: true, name: 'Subscribe'})
			).toBeHidden();

			await page.keyboard.press('Escape');
		});

		await test.step('The child folder cannot be unsubscribed from while the parent folder is subscribed', async () => {
			await assetsPage.gotoFolder(
				String(parentFolder.id),
				parentFolderTitle
			);

			await assetsPage.changeVisualizationMode('Table');

			await page
				.getByRole('button', {name: `${childFolderTitle} Actions`})
				.click();

			await expect(
				page.getByRole('menuitem', {exact: true, name: 'Unsubscribe'})
			).toBeDisabled();

			await page
				.getByRole('menuitem', {exact: true, name: 'Show Details'})
				.click();

			await expect(
				page.getByRole('button', {exact: true, name: 'Unsubscribe'})
			).toBeDisabled();
		});

		await test.step('Unsubscribe from the parent folder in the info panel', async () => {
			await assetsPage.gotoFiles();

			await page
				.getByRole('button', {name: `${parentFolderTitle} Actions`})
				.click();

			await page
				.getByRole('menuitem', {exact: true, name: 'Show Details'})
				.click();

			await page
				.getByRole('button', {exact: true, name: 'Unsubscribe'})
				.click();

			await waitForAlert(
				page,
				`Success:You have successfully unsubscribed from ${parentFolderTitle}.`
			);

			await expect(
				page.getByRole('button', {exact: true, name: 'Subscribe'})
			).toBeEnabled();
		});
	}
);
