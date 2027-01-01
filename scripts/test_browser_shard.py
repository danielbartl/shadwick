"""Every browser class belongs to exactly one component shard, including newly added classes."""
import importlib.util
from pathlib import Path
import re
import tempfile
import unittest

SPEC = importlib.util.spec_from_file_location('browser_shard', Path(__file__).with_name('browser-shard.py'))
shards = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(shards)


class BrowserShardTest(unittest.TestCase):
    def test_all_component_browser_classes_are_covered_once(self):
        classes = shards.browser_classes(shards.ROOT)
        selected = [shards.select_shard(classes, index, 6).split(',') for index in range(6)]
        flattened = [name for group in selected for name in group]
        self.assertEqual(sorted(flattened), classes)
        self.assertEqual(len(flattened), len(set(flattened)))
        for name in shards.SPLIT_BY_SKIN:
            self.assertNotIn(name, flattened)
        self.assertIn('ChartFormatBrowserTest', flattened)
        workflow = (shards.ROOT / '.github/workflows/build.yml').read_text()
        self.assertEqual(re.findall(r'group: components-(\d), shard: (\d)}', workflow), [(str(i), str(i)) for i in range(6)])

    def test_classes_split_by_skin_run_once_in_every_skin(self):
        java = (shards.ROOT / 'shadwick-core/src/main/java/dev/jbaby/shadwick/Skin.java').read_text()
        skins = sorted(name.lower() for name in re.findall(r'^ {4}([A-Z]+)[,;]$', java, re.MULTILINE))
        workflow = (shards.ROOT / '.github/workflows/build.yml').read_text()
        for group, name in [('showcase', 'ShowcaseBrowserTest'), ('parity', 'QuickParityBrowserTest')]:
            with self.subTest(group=group):
                jobs = re.findall(rf"group: {group}-\w+, skins: '?([a-z,]+)'?}}", workflow)
                self.assertEqual(sorted(skin for job in jobs for skin in job.split(',')), skins)
                self.assertIn(f'-Dtest={name} -Dshadwick.browser.skins="$BROWSER_SKINS"', workflow)

    def test_new_tagged_browser_class_is_discovered(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            sources = root / 'shadwick-examples/src/test/java/example'
            sources.mkdir(parents=True)
            (sources / 'FutureBrowserTest.java').write_text('@Tag("browser") class FutureBrowserTest {}')
            self.assertEqual(shards.browser_classes(root), ['FutureBrowserTest'])
            (sources / 'ForgottenTest.java').write_text('@Tag("browser") class ForgottenTest {}')
            with self.assertRaisesRegex(ValueError, 'naming convention'):
                shards.browser_classes(root)

    def test_invalid_or_empty_shard_cannot_silently_run_all_tests(self):
        for index, count in [(0, 0), (-1, 4), (4, 4), (1, 2)]:
            with self.subTest(index=index, count=count), self.assertRaises(ValueError):
                shards.select_shard(['OneBrowserTest'], index, count)


if __name__ == '__main__':
    unittest.main()
